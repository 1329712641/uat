package com.uat.common.util;

import org.springframework.beans.BeanUtils;

public final class BeanCopyUtil {

    private BeanCopyUtil() {
    }

    public static <T> T copy(Object source, Class<T> targetClass) {
        try {
            T target = targetClass.getDeclaredConstructor().newInstance();
            BeanUtils.copyProperties(source, target);
            return target;
        } catch (Exception exception) {
            throw new IllegalStateException("copy bean failed", exception);
        }
    }
}
