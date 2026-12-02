package tickets.support;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Assertions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

/**
 * Checks how the application is organised, the way a senior developer would in a code review:
 * which class answers a request, what that class needs, and where data lives.
 *
 * It never looks at the names of your classes, packages or methods. It looks at roles only:
 * the class Spring calls for a request, the objects its constructor asks for, and whether those are
 * marked as a service or a repository. Any sensibly layered solution passes.
 */
public final class Architecture {

    private final ApplicationContext context;

    public Architecture(ApplicationContext context) {
        this.context = context;
    }

    /** One endpoint, for example GET /api/flights/1, and the class that answers it. */
    public record Endpoint(String description, Class<?> controller) {
    }

    public Endpoint endpoint(String method, String path) {
        String description = method + " " + path;
        try {
            RequestMappingHandlerMapping mapping =
                    context.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
            MockHttpServletRequest request = new MockHttpServletRequest(method, path);
            ServletRequestPathUtils.parseAndCache(request);
            HandlerExecutionChain chain = mapping.getHandler(request);
            if (chain != null && chain.getHandler() instanceof HandlerMethod handlerMethod) {
                return new Endpoint(description, ClassUtils.getUserClass(handlerMethod.getBeanType()));
            }
        } catch (AssertionError e) {
            throw e;
        } catch (Exception e) {
            // fall through to the failure below
        }
        return Assertions.fail("No method in your code answers " + description
                + ". That endpoint was built in an earlier ticket and must keep working.");
    }

    // ------------------------------------------------------------------ rules

    /** Rule: the controller asks for at least one service in its constructor. */
    public void controllerReceivesAService(Endpoint endpoint) {
        Class<?> controller = endpoint.controller();
        List<Class<?>> needs = constructorNeeds(controller);
        if (services(needs).isEmpty()) {
            Assertions.fail(intro(endpoint) + " It should receive a service through its constructor"
                    + " (a class marked as a service, holding the rules and decisions), but "
                    + describeNeeds(controller, needs) + ".");
        }
    }

    /** Rule: no field injection. Dependencies arrive through the constructor. */
    public void noFieldInjection(Class<?> type, String role) {
        for (Field field : type.getDeclaredFields()) {
            if (AnnotatedElementUtils.hasAnnotation(field, Autowired.class)) {
                Assertions.fail("The " + role + " " + type.getSimpleName() + " gets its field '" + field.getName()
                        + "' filled in by field injection. Ask for it as a constructor parameter instead and make the"
                        + " field final, so everyone can see what the class needs and it can never exist half-built.");
            }
        }
    }

    /** Rule: this class keeps no data (maps, lists, counters) in its fields. */
    public void keepsNoData(Class<?> type, String role, String whereItBelongs) {
        for (Field field : type.getDeclaredFields()) {
            if (field.isSynthetic()) {
                continue;
            }
            if (isDataHolder(field.getType()) && !isUnmodifiable(field, instanceOf(type, field))) {
                Assertions.fail("The " + role + " " + type.getSimpleName() + " still keeps data itself: its field '"
                        + field.getName() + "' is a " + field.getType().getSimpleName() + ". " + whereItBelongs);
            }
        }
    }

    /** Rule: the controller does not talk to a repository directly. */
    public void controllerDoesNotUseARepository(Endpoint endpoint) {
        Class<?> controller = endpoint.controller();
        for (Class<?> need : allNeeds(controller)) {
            for (Class<?> bean : beanClasses(need)) {
                if (isRepository(bean)) {
                    Assertions.fail(intro(endpoint) + " It uses the repository " + bean.getSimpleName()
                            + " directly. The direction is controller -> service -> repository:"
                            + " a controller asks a service, and only the service talks to storage.");
                }
            }
        }
    }

    /**
     * Rule: at least one service behind this endpoint reaches storage through an interface,
     * and the object Spring passes in for that interface is marked as a repository.
     */
    public void servicesUseStorageThroughAnInterface(Endpoint endpoint) {
        List<Class<?>> services = services(constructorNeeds(endpoint.controller()));
        if (services.isEmpty()) {
            controllerReceivesAService(endpoint);
        }
        boolean throughInterface = false;
        for (Class<?> service : services) {
            keepsNoData(service, "service", "Storing and finding is the job of a repository."
                    + " The service asks the repository and makes the decisions.");
            noFieldInjection(service, "service");
            for (Class<?> need : constructorNeeds(service)) {
                boolean repositoryBehind = beanClasses(need).stream().anyMatch(Architecture::isRepository);
                if (!repositoryBehind) {
                    continue;
                }
                if (!need.isInterface()) {
                    Assertions.fail("The service " + service.getSimpleName() + " (used for " + endpoint.description()
                            + ") asks for the class " + need.getSimpleName() + " in its constructor. It should ask for"
                            + " an interface that says what storage can do, and the class marked as a repository"
                            + " should implement that interface. Then stage 5 can swap in a database without"
                            + " changing the service.");
                }
                throughInterface = true;
            }
        }
        if (!throughInterface) {
            Assertions.fail("The services used for " + endpoint.description() + " are "
                    + simpleNames(services) + ". At least one of them should ask, in its constructor, for an"
                    + " interface whose implementation is a class marked as a repository, but none does.");
        }
    }

    /** Rule: no changeable static fields anywhere in the application. */
    public void noStaticState(String basePackage) {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter((reader, factory) -> true);
        for (BeanDefinition definition : scanner.findCandidateComponents(basePackage)) {
            Class<?> type;
            try {
                type = Class.forName(definition.getBeanClassName());
            } catch (ClassNotFoundException | LinkageError e) {
                continue;
            }
            for (Field field : type.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) || field.isSynthetic() || field.isEnumConstant()) {
                    continue;
                }
                boolean changeable = !Modifier.isFinal(field.getModifiers());
                if (!changeable && isDataHolder(field.getType())) {
                    changeable = !isUnmodifiable(field, null);
                }
                if (changeable) {
                    Assertions.fail("The class " + type.getSimpleName() + " has a static field '" + field.getName()
                            + "' that can change while the application runs. Static data is shared by everything,"
                            + " cannot be replaced and survives from one test to the next. Shared data belongs in the"
                            + " fields of a repository object that Spring creates once.");
                }
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    /** The services (by class) among a list of needed types. */
    public List<Class<?>> services(List<Class<?>> needs) {
        Set<Class<?>> result = new LinkedHashSet<>();
        for (Class<?> need : needs) {
            for (Class<?> bean : beanClasses(need)) {
                if (AnnotatedElementUtils.hasAnnotation(bean, Service.class)) {
                    result.add(bean);
                }
            }
        }
        return new ArrayList<>(result);
    }

    /** The parameter types of the constructor Spring uses to create this class. */
    public List<Class<?>> constructorNeeds(Class<?> type) {
        Constructor<?>[] constructors = type.getDeclaredConstructors();
        Constructor<?> chosen = null;
        if (constructors.length == 1) {
            chosen = constructors[0];
        } else {
            for (Constructor<?> constructor : constructors) {
                if (AnnotatedElementUtils.hasAnnotation(constructor, Autowired.class)) {
                    chosen = constructor;
                }
            }
        }
        return chosen == null ? List.of() : List.of(chosen.getParameterTypes());
    }

    private List<Class<?>> allNeeds(Class<?> type) {
        List<Class<?>> needs = new ArrayList<>(constructorNeeds(type));
        for (Field field : type.getDeclaredFields()) {
            if (AnnotatedElementUtils.hasAnnotation(field, Autowired.class)) {
                needs.add(field.getType());
            }
        }
        return needs;
    }

    /** The classes of the beans Spring would pass in for this type. */
    private List<Class<?>> beanClasses(Class<?> type) {
        List<Class<?>> result = new ArrayList<>();
        try {
            for (String name : context.getBeanNamesForType(type)) {
                Class<?> beanType = context.getType(name);
                if (beanType != null) {
                    result.add(ClassUtils.getUserClass(beanType));
                }
            }
        } catch (RuntimeException e) {
            // a type Spring knows nothing about: no beans
        }
        return result;
    }

    private static boolean isRepository(Class<?> type) {
        // From stage 5 on a repository may be a Spring Data interface: Spring builds the object behind it.
        if (org.springframework.data.repository.Repository.class.isAssignableFrom(type)) {
            return true;
        }
        return AnnotatedElementUtils.hasAnnotation(type, Repository.class);
    }

    private static boolean isDataHolder(Class<?> type) {
        return Map.class.isAssignableFrom(type) || Collection.class.isAssignableFrom(type)
                || AtomicLong.class.isAssignableFrom(type) || AtomicInteger.class.isAssignableFrom(type)
                ;
    }

    /** The bean of this class (to read a field's value), or null for a static field or when there is none. */
    private Object instanceOf(Class<?> type, Field field) {
        if (Modifier.isStatic(field.getModifiers())) {
            return null;
        }
        try {
            return context.getBeansOfType(type).values().stream().findFirst().orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** True when the field holds a fixed, read-only collection (a constant), which is not "data". */
    private static boolean isUnmodifiable(Field field, Object owner) {
        try {
            if (owner == null && !Modifier.isStatic(field.getModifiers())) {
                return false;
            }
            field.setAccessible(true);
            Object value = field.get(owner);
            if (value == null) {
                return false;
            }
            String name = value.getClass().getName();
            return name.startsWith("java.util.ImmutableCollections") || name.contains("Unmodifiable")
                    || name.startsWith("java.util.Collections$Empty") || name.startsWith("java.util.Collections$Singleton");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static String intro(Endpoint endpoint) {
        return "The class that answers " + endpoint.description() + " is " + endpoint.controller().getSimpleName() + ".";
    }

    private String describeNeeds(Class<?> type, List<Class<?>> needs) {
        if (needs.isEmpty()) {
            return type.getDeclaredConstructors().length > 1
                    ? "it has several constructors and none is marked for Spring to use"
                    : "its constructor asks for nothing";
        }
        return "its constructor only asks for " + simpleNames(needs) + ", and none of those is marked as a service";
    }

    private static String simpleNames(List<Class<?>> types) {
        return types.stream().map(Class::getSimpleName).toList().toString();
    }
}
