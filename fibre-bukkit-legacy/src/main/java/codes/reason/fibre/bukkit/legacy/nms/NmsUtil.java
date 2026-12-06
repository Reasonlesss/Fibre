package codes.reason.fibre.bukkit.legacy.nms;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NmsUtil {

    private static final MethodHandles.Lookup LOOKUP = MethodHandles.publicLookup();
    private static final String CRAFT_PACKAGE = Bukkit.getServer().getClass().getPackage().getName();
    private static final String VERSION = CRAFT_PACKAGE.substring(CRAFT_PACKAGE.lastIndexOf('.') + 1);
    private static final Class<?> CRAFT_ENTITY = craftClass("entity.CraftEntity");
    private static final Class<?> ENTITY = nmsClass("Entity");
    private static final MethodHandle GET_HANDLE = method(CRAFT_ENTITY, "getHandle", ENTITY);

    private NmsUtil() {
        throw new UnsupportedOperationException();
    }

    // relative to org.bukkit.craftbukkit.<version>, such as "entity.CraftPlayer"
    public static Class<?> craftClass(String name) {
        return find(CRAFT_PACKAGE + "." + name);
    }

    // relative to net.minecraft.server.<version>, such as "EntityPlayer"
    public static Class<?> nmsClass(String name) {
        return find("net.minecraft.server." + VERSION + "." + name);
    }

    public static Object handle(Entity entity) {
        try {
            return GET_HANDLE.invoke(entity);
        } catch (Throwable e) {
            throw failure(e);
        }
    }

    // a public instance method, adapted to take its owner as an Object so callers needn't know the class
    public static MethodHandle method(Class<?> owner, String name, Class<?> returnType, Class<?>... parameters) {
        try {
            MethodHandle handle = LOOKUP.findVirtual(owner, name, MethodType.methodType(returnType, parameters));
            return handle.asType(handle.type().changeParameterType(0, Object.class));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't find %s#%s".formatted(owner.getName(), name), e);
        }
    }

    // for a MethodHandle call, which throws Throwable: unchecked failures pass through, anything else is wrapped
    public static RuntimeException failure(Throwable e) {
        if (e instanceof RuntimeException runtime) {
            return runtime;
        }
        if (e instanceof Error error) {
            throw error;
        }
        return new IllegalStateException(e);
    }

    private static Class<?> find(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Couldn't find %s".formatted(name), e);
        }
    }
}
