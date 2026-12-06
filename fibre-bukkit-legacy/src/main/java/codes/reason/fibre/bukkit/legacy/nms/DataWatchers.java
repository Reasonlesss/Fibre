package codes.reason.fibre.bukkit.legacy.nms;

import java.lang.invoke.MethodHandle;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DataWatchers {

    private static final Class<?> WATCHER = NmsUtil.nmsClass("DataWatcher");
    private static final MethodHandle GET_WATCHER = NmsUtil.method(NmsUtil.nmsClass("Entity"), "getDataWatcher", WATCHER);
    private static final MethodHandle GET_BYTE = NmsUtil.method(WATCHER, "getByte", byte.class, int.class);
    private static final MethodHandle WATCH = NmsUtil.method(WATCHER, "watch", void.class, int.class, Object.class);

    private DataWatchers() {
        throw new UnsupportedOperationException();
    }

    public static byte getByte(Entity entity, int index) {
        try {
            return (byte) GET_BYTE.invoke(watcher(entity), index);
        } catch (Throwable e) {
            throw NmsUtil.failure(e);
        }
    }

    // the value has to be the type the index was registered with, such as a Byte for a byte
    public static void set(Entity entity, int index, Object value) {
        try {
            WATCH.invoke(watcher(entity), index, value);
        } catch (Throwable e) {
            throw NmsUtil.failure(e);
        }
    }

    private static Object watcher(Entity entity) throws Throwable {
        return GET_WATCHER.invoke(NmsUtil.handle(entity));
    }
}
