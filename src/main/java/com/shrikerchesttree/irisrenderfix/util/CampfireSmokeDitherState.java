package com.shrikerchesttree.irisrenderfix.util;

import java.lang.reflect.Method;

public final class CampfireSmokeDitherState {
    private static volatile boolean fragmentPatchReady;
    private static volatile boolean coverageBlendReady;

    private static volatile boolean irisApiLookupAttempted;
    private static volatile Object irisApiInstance;
    private static volatile Method isShaderPackInUseMethod;

    private CampfireSmokeDitherState() {
    }

    public static boolean isShaderPackInUse() {
        resolveIrisApi();

        Object api = irisApiInstance;
        Method method = isShaderPackInUseMethod;
        if (api == null || method == null) {
            return false;
        }

        try {
            return Boolean.TRUE.equals(method.invoke(api));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return false;
        }
    }

    public static boolean isFragmentPatchReady() {
        return fragmentPatchReady;
    }

    public static void setFragmentPatchReady(boolean ready) {
        fragmentPatchReady = ready;
    }

    public static boolean isCoverageBlendReady() {
        return coverageBlendReady;
    }

    public static void setCoverageBlendReady(boolean ready) {
        coverageBlendReady = ready;
    }

    private static void resolveIrisApi() {
        if (irisApiLookupAttempted) {
            return;
        }

        synchronized (CampfireSmokeDitherState.class) {
            if (irisApiLookupAttempted) {
                return;
            }

            try {
                Class<?> apiClass = Class.forName(
                        "net.irisshaders.iris.api.v0.IrisApi",
                        false,
                        CampfireSmokeDitherState.class.getClassLoader()
                );
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Method shaderCheck = apiClass.getMethod("isShaderPackInUse");

                irisApiInstance = api;
                isShaderPackInUseMethod = shaderCheck;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                irisApiInstance = null;
                isShaderPackInUseMethod = null;
            } finally {
                irisApiLookupAttempted = true;
            }
        }
    }
}
