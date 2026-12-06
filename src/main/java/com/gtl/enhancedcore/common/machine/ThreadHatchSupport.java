package com.gtl.enhancedcore.common.machine;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 线程仓（gtlmodular {@code IThreadHatchPart}）的只读桥接。
 *
 * <p>增强版核心不依赖 gtlmodular 编译，避免在没装 gtlmodular 的环境里加载失败；
 * 运行期按接口名反射识别线程仓，并读取其已经按档位换算好的 {@code getThreads()}。
 * 没装线程仓（或结构未成形）时返回 0，由调用方决定下限。
 */
public final class ThreadHatchSupport {

    /** gtlmodular 线程仓接口与取线程方法。 */
    private static final String THREAD_HATCH_INTERFACE = "com.gtlmodular.common.machine.thread.IThreadHatchPart";
    private static final String GET_THREADS = "getThreads";

    private static final Map<Class<?>, Optional<Method>> GET_THREADS_CACHE = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Boolean> IMPLEMENTS_CACHE = new ConcurrentHashMap<>();

    private ThreadHatchSupport() {}

    /** 结构里所有线程仓提供的线程数之和；没有线程仓返回 0。 */
    public static int threads(IMultiController controller) {
        if (controller == null || !controller.isFormed()) return 0;
        long total = 0;
        for (IMultiPart part : controller.getParts()) {
            total += threadsOf(part);
            if (total >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        }
        return (int) total;
    }

    /** 单个部件提供的线程数；不是线程仓返回 0。 */
    public static int threadsOf(Object part) {
        if (part == null) return 0;
        Class<?> type = part.getClass();
        if (!implementsThreadHatch(type)) return 0;
        Optional<Method> method = GET_THREADS_CACHE.computeIfAbsent(type, ThreadHatchSupport::findGetThreads);
        if (method.isEmpty()) return 0;
        try {
            Object value = method.get().invoke(part);
            return value instanceof Number number ? Math.max(0, number.intValue()) : 0;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return 0;
        }
    }

    private static Optional<Method> findGetThreads(Class<?> type) {
        try {
            Method method = type.getMethod(GET_THREADS);
            method.setAccessible(true);
            return Optional.of(method);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return Optional.empty();
        }
    }

    private static boolean implementsThreadHatch(Class<?> type) {
        return IMPLEMENTS_CACHE.computeIfAbsent(type, t -> implementsNamedInterface(t, THREAD_HATCH_INTERFACE));
    }

    private static boolean implementsNamedInterface(Class<?> type, String interfaceName) {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Class<?> candidate : current.getInterfaces()) {
                if (candidate.getName().equals(interfaceName)
                        || implementsNamedInterface(candidate, interfaceName)) {
                    return true;
                }
            }
        }
        return false;
    }
}
