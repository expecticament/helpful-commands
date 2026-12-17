package com.expecticament.helpfulcommands.api.internal;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.HelpfulCommandsAPIProvider;

import java.lang.reflect.Method;

public final class ApiRegistrationUtil {
    private static final Method REGISTER;
    private static final Method UNREGISTER;

    static {
        try {
            REGISTER = HelpfulCommandsAPIProvider.class.getDeclaredMethod("register", HelpfulCommandsAPI.class);
            REGISTER.setAccessible(true);

            UNREGISTER = HelpfulCommandsAPIProvider.class.getDeclaredMethod("unregister");
            UNREGISTER.setAccessible(true);
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private ApiRegistrationUtil() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static void registerProvider(HelpfulCommandsAPI api) {
        try {
            REGISTER.invoke(null, api);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to register Helpful Commands API", e);
        }
    }

    public static void unregisterProvider() {
        try {
            UNREGISTER.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to unregister Helpful Commands API", e);
        }
    }
}
