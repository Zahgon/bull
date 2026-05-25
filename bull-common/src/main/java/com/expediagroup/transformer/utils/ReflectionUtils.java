/**
 * Copyright (C) 2019-2026 Expedia, Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.expediagroup.transformer.utils;

import static java.lang.invoke.LambdaMetafactory.metafactory;
import static java.lang.invoke.MethodHandles.lookup;
import static java.lang.invoke.MethodHandles.privateLookupIn;
import static java.lang.invoke.MethodType.methodType;
import static java.lang.reflect.Modifier.isPublic;
import static org.apache.commons.lang3.ArrayUtils.isEmpty;
import static org.apache.commons.lang3.StringUtils.capitalize;
import static com.expediagroup.transformer.cache.CacheManagerFactory.getCacheManager;
import static com.expediagroup.transformer.constant.MethodPrefix.GET;
import static com.expediagroup.transformer.constant.MethodPrefix.IS;
import static com.expediagroup.transformer.constant.MethodPrefix.SET;
import java.lang.annotation.Annotation;
import java.lang.invoke.CallSite;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.UndeclaredThrowableException;
import java.lang.reflect.WildcardType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import com.expediagroup.transformer.cache.CacheManager;
import com.expediagroup.transformer.error.InvalidBeanException;
import com.expediagroup.transformer.error.MissingFieldException;
import com.expediagroup.transformer.error.MissingMethodException;
import com.expediagroup.transformer.model.EmptyValue;
import com.expediagroup.transformer.model.ItemType;
import com.expediagroup.transformer.model.MapElemType;
import com.expediagroup.transformer.model.MapType;

/**
 * Reflection class utils.
 */
public final class ReflectionUtils {

    /**
     * boolean type name.
     */
    private static final String BOOLEAN = "boolean";

    /**
     * Regex for identify setter methods.
     */
    private static final String SETTER_METHOD_NAME_REGEX = "^set[A-Z].*";

    /**
     * Regex for identify getter methods.
     */
    private static final String GETTER_METHOD_NAME_REGEX = "^(get|is)[A-Z].*";

    /**
     * Regex for identify dots into a string.
     */
    private static final String DOT_SPLIT_REGEX = "\\.";

    /**
     * Method Handles lookup.
     */
    private static final MethodHandles.Lookup METHOD_HANDLES_LOOKUP = lookup();

    /**
     * CacheManager instance {@link CacheManager}.
     */
    private static final CacheManager CACHE_MANAGER = getCacheManager("reflectionUtils");

    /**
     * Invokes the method.
     * @param method the method to be invoked.
     * @param target the class on which invoke the method
     * @param args the method parameters
     * @return the method result
     */
    public Object invokeMethod(final Method method, final Object target, final Object... args) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Checks if the given method is a setter.
     * @param method the method to be checked
     * @return true if the method is a setter method, false otherwise
     */
    public boolean isSetter(final Method method) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Checks if the given method is a getter.
     * @param method the method to be checked
     * @return true if the method is a getter method, false otherwise
     */
    public boolean isGetter(final Method method) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Gets the value of a field.
     * @param target the field's class
     * @param field the field {@link Field}
     * @return the field value
     */
    public Object getFieldValue(final Object target, final Field field) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Gets the value of a field through getter method.
     * @param target the field's class
     * @param fieldName the field name
     * @param fieldType the field type
     * @return the field value
     */
    @SuppressWarnings("unchecked")
    public Object getFieldValue(final Object target, final String fieldName, final Class<?> fieldType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Returns the getter method for the given field.
     * @param fieldClass the field's class
     * @param fieldName the field name
     * @param fieldType the field type
     * @return the getter method
     */
    private Method getGetterMethod(final Class<?> fieldClass, final String fieldName, final Class<?> fieldType) {
        final String cacheKey = "GetterMethod-" + fieldClass.getName() + '-' + fieldName;
        return CACHE_MANAGER.getFromCache(cacheKey, Method.class).orElseGet(() -> {
            try {
                var method = fieldClass.getMethod(getGetterMethodPrefix(fieldType) + capitalize(fieldName));
                method.setAccessible(true);
                CACHE_MANAGER.cacheObject(cacheKey, method);
                return method;
            } catch (NoSuchMethodException e) {
                throw new MissingFieldException(fieldClass.getName() + " hasn't a field called: " + fieldName + ".");
            }
        });
    }

    /**
     * Returns the getter method for the given field.
     * @param fieldClass the field's class
     * @param fieldName the field name
     * @return the getter method
     */
    private Function getGetterMethodFunction(final Class<?> fieldClass, final String fieldName) {
        final String cacheKey = "getGetterMethodFunction-" + fieldClass.getName() + '-' + fieldName;
        return CACHE_MANAGER.getFromCache(cacheKey, Function.class).orElseGet(() -> {
            Function function;
            try {
                Class<?> fieldType = getDeclaredFieldType(fieldName, fieldClass);
                var privateLookupIn = privateLookupIn(fieldClass, METHOD_HANDLES_LOOKUP);
                CallSite site = metafactory(privateLookupIn, "apply", methodType(Function.class), methodType(Object.class, Object.class), privateLookupIn.findVirtual(fieldClass, getGetterMethodPrefix(fieldType) + capitalize(fieldName), methodType(fieldType)), methodType(fieldType, fieldClass));
                function = (Function) site.getTarget().invokeExact();
            } catch (NoSuchFieldException | MissingFieldException e) {
                throw new MissingFieldException(e.getMessage());
            } catch (NoSuchMethodException e) {
                throw new MissingMethodException();
            } catch (Throwable e) {
                throw new InvalidBeanException(e.getMessage(), e);
            }
            CACHE_MANAGER.cacheObject(cacheKey, function);
            return function;
        });
    }

    /**
     * Returns (if existing) the field's given type annotation.
     * @param field the field that should have the annotation
     * @param annotationClazz the annotation type
     * @param <A> the annotation type object
     * @return the annotation
     */
    public <A extends Annotation> A getFieldAnnotation(final Field field, final Class<A> annotationClazz) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Returns (if existing) the constructor parameter's given type annotation.
     * @param parameter the field that should have the annotation
     * @param annotationClazz the annotation type
     * @param declaringClassName the class name that contains the parameter
     * @param <A> the annotation type object
     * @return the annotation
     */
    public <A extends Annotation> A getParameterAnnotation(final Parameter parameter, final Class<A> annotationClazz, final String declaringClassName) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Returns (if existing) the element's given type annotation.
     * @param element the element that should have the annotation
     * @param annotationClazz the annotation type
     * @param cacheKey the cache key to use
     * @param <A> the annotation type object
     * @return the annotation
     */
    private <A extends Annotation> A getAnnotation(final AnnotatedElement element, final Class<A> annotationClazz, final String cacheKey) {
        return CACHE_MANAGER.getFromCache(cacheKey, annotationClazz).orElseGet(() -> {
            A annotation = element.getAnnotation(annotationClazz);
            CACHE_MANAGER.cacheObject(cacheKey, annotation);
            return annotation;
        });
    }

    /**
     * Gets the value of a field.
     * @param target the field's class
     * @param fieldName the field name
     * @return the field value
     */
    private Object getFieldValueDirectAccess(final Object target, final String fieldName) {
        try {
            var field = getDeclaredField(fieldName, target.getClass());
            return field.get(target);
        } catch (MissingFieldException e) {
            throw e;
        } catch (final Exception e) {
            throw handleReflectionException(e);
        }
    }

    /**
     * Return the field of the given class.
     * @param fieldName the name of the field to retrieve.
     * @param targetClass the field's class
     * @return the field corresponding to the given name.
     */
    private Field getClassDeclaredField(final String fieldName, final Class<?> targetClass) {
        final String cacheKey = "ClassDeclaredField-" + targetClass.getName() + "-" + fieldName;
        return CACHE_MANAGER.getFromCache(cacheKey, Field.class).orElseGet(() -> {
            Field field;
            try {
                field = targetClass.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                Class<?> superclass = targetClass.getSuperclass();
                if (!superclass.equals(Object.class)) {
                    field = getClassDeclaredField(fieldName, superclass);
                } else {
                    throw new MissingFieldException(targetClass.getName() + " does not contain field: " + fieldName);
                }
            } catch (final Exception e) {
                throw handleReflectionException(e);
            }
            field.setAccessible(true);
            CACHE_MANAGER.cacheObject(cacheKey, field);
            return field;
        });
    }

    /**
     * Return the field of the given class.
     * @param fieldName the name of the field to retrieve.
     * @param targetClass the field's class
     * @return the field corresponding to the given name.
     */
    public Field getDeclaredField(final String fieldName, final Class<?> targetClass) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Return the class of the given field.
     * @param fieldName the name of the filed to retrieve.
     * @param clazz the field's class
     * @return the class field of the given field.
     */
    public Class<?> getDeclaredFieldType(final String fieldName, final Class<?> clazz) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Set the value of a field.
     * @param target the field's class
     * @param fieldName the field name to set
     * @param fieldValue the value to set
     */
    public void setFieldValue(final Object target, final String fieldName, final Object fieldValue) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Set the value of a field.
     * @param target the field's class
     * @param field the field to set
     * @param fieldValue the value to set
     */
    public void setFieldValue(final Object target, final Field field, final Object fieldValue) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Set the value of a field through {@link Field#set} method.
     * @param target the field's class
     * @param field the field to set
     * @param fieldValue the value to set
     */
    void setFieldValueWithoutSetterMethod(final Object target, final Field field, final Object fieldValue) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * If an object is encapsulated into a type: {@link Optional} the contained object is returned.
     * @param target the object to check
     * @return the encapsulated object (if any)
     */
    private Object getRealTarget(final Object target) {
        if (target instanceof Optional<?> opt) {
            // empty Optional unwraps to null; the caller's null-check then short-circuits field traversal
            return opt.orElse(null);
        }
        return target;
    }

    /**
     * The getter method prefix based on the field type.
     * @param fieldType the field class
     * @return the method prefix (get or is)
     */
    private String getGetterMethodPrefix(final Class<?> fieldType) {
        final String cacheKey = "GetterMethodPrefix-" + fieldType.getName();
        return CACHE_MANAGER.getFromCache(cacheKey, String.class).orElseGet(() -> {
            String res = Boolean.class.equals(fieldType) || fieldType.getName().equals(BOOLEAN) ? IS.getPrefix() : GET.getPrefix();
            CACHE_MANAGER.cacheObject(cacheKey, res);
            return res;
        });
    }

    /**
     * Gets the setter method for a specific field.
     * @param fieldClass class containing the field
     * @param fieldName the name of the field to be retrieved
     * @param fieldType the field class
     * @return the setter method
     * @throws MissingMethodException if the method does not exists
     */
    public Method getSetterMethodForField(final Class<?> fieldClass, final String fieldName, final Class<?> fieldType) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Gets the generic infer type of an object.
     * @param field the field containing the generic
     * @return the generic type class
     */
    public Class<?> getGenericFieldType(final Field field) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Retrieves the generic class of a {@link ParameterizedType}.
     * @param genericType the generic type for which the class has to be retrieved
     * @return the generic class type
     */
    private Class<?> getGenericClassType(final ParameterizedType genericType) {
        return getGenericClassType(genericType.getActualTypeArguments());
    }

    /**
     * Retrieves the generic class of a {@link WildcardType}.
     * @param genericType the generic type for which the class has to be retrieved
     * @return the generic class type
     */
    private Class<?> getGenericClassType(final WildcardType genericType) {
        return getGenericClassType(isEmpty(genericType.getLowerBounds()) ? genericType.getUpperBounds() : genericType.getLowerBounds());
    }

    /**
     * Retrieves the generic class from the field's argument types.
     * @param actualTypeArguments the field type arguments
     * @return the generic class type
     */
    private Class<?> getGenericClassType(final Type[] actualTypeArguments) {
        if (actualTypeArguments.length == 0) {
            return null;
        }
        return actualTypeArguments[0] instanceof WildcardType wt ? getGenericClassType(wt) : (Class<?>) actualTypeArguments[0];
    }

    /**
     * Gets the generic infer type of a map object.
     * @param fieldType the field containing the generic
     * @param declaringClass the class containing the field
     * @param fieldName the field name
     * @return the generic type class
     */
    public MapType getMapGenericType(final Type fieldType, final String declaringClass, final String fieldName) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Retrieves the generic class of the objects contained in the map.
     * It could be {@link ItemType} in case the object is primitive or is a collection
     * It could be {@link MapType} in case the object is a {@link Map}
     * @param fieldType the field containing the generic
     * @param declaringClass the class containing the field
     * @param fieldName the field name
     * @return the generic class of the objects contained in the map.
     */
    private MapElemType getMapElemType(final Type fieldType, final String declaringClass, final String fieldName) {
        final String cacheKey = "MapElemType-" + declaringClass + "-" + fieldType.getTypeName() + '-' + fieldName;
        return CACHE_MANAGER.getFromCache(cacheKey, MapElemType.class).orElseGet(() -> {
            final Class<?> argumentTypeClass = getArgumentTypeClass(fieldType, declaringClass, fieldName, false);
            final MapElemType res;
            if (Map.class.isAssignableFrom(argumentTypeClass)) {
                res = getMapGenericType(fieldType, declaringClass, fieldName);
            } else {
                res = buildItemType(fieldType, declaringClass, fieldName);
            }
            CACHE_MANAGER.cacheObject(cacheKey, res);
            return res;
        });
    }

    /**
     * Builds the {@link ItemType} object from a given object.
     * @param argument the object from which the class has to be retrieved
     * @param declaringClass the class containing the field of which the argument belongs to
     * @param fieldName the field name of which the argument belongs to
     * @return the {@link ItemType} object
     */
    private ItemType buildItemType(final Object argument, final String declaringClass, final String fieldName) {
        return ItemType.builder().objectClass(getArgumentTypeClass(argument, declaringClass, fieldName, false)).genericClass(getArgumentTypeClass(argument, declaringClass, fieldName, true)).build();
    }

    /**
     * Gets the class of a given object.
     * @param argument the object from which the class has to be retrieved
     * @param declaringClass the class containing the field of which the argument belongs to
     * @param fieldName the field name of which the argument belongs to
     * @param getNestedGenericClass if true it retrieves the class of the object generic (if any). i.e. {@code argument = List<String>;}
     *                              returns {@code String}, if false returns {@code List}
     * @return the given argument class type
     */
    public Class<?> getArgumentTypeClass(final Object argument, final String declaringClass, final String fieldName, final boolean getNestedGenericClass) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Gets the type of an array.
     * @param arrayField the array
     * @return the array class
     */
    public Class<?> getArrayType(final Field arrayField) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }

    /**
     * Throws the right exception.
     * @param ex the exception
     * @return the exception to be thrown
     */
    RuntimeException handleReflectionException(final Exception ex) {
        throw new UnsupportedOperationException("STUB: not implemented");
    }
}
