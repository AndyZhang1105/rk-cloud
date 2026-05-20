package com.rk.cloud.ws.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 转换对象工具.
 *
 * @author jin
 */
public final class JsonUtils {

	private JsonUtils() {

	}

	/**
	 * 使用 fastjson 将一个对象转换为另一个对象.
	 *
	 * @param jsonString  源字符串
	 * @param targetClass 目标对象的类
	 * @param <T>         目标对象的类型
	 * @return 转换后的目标对象
	 */
	public static <T> T parseObject(String jsonString, Class<T> targetClass) {
		return StringUtils.isBlank(jsonString) ? null : JSON.parseObject(jsonString, targetClass);
	}

	/**
	 * 使用 fastjson 将一个对象转换为另一个对象.
	 *
	 * @param source      源对象
	 * @param targetClass 目标对象的类
	 * @param <S>         源对象的类型
	 * @param <T>         目标对象的类型
	 * @return 转换后的目标对象
	 */
	public static <S, T> T toObject(S source, Class<T> targetClass) {
		if (source == null) {
			return null;
		}
		return JSON.parseObject(JSON.toJSONString(source), targetClass);
	}

	/**
	 * 使用 fastjson 将一个 Map 转换为对象.
	 *
	 * @param map         源 Map
	 * @param targetClass 目标对象的类
	 * @param <T>         目标对象的类型
	 * @return 转换后的目标对象
	 */
	public static <T> T toObject(Map<String, Object> map, Class<T> targetClass) {
		if (map == null) {
			return null;
		}
		return JSON.parseObject(JSON.toJSONString(map), targetClass);
	}


	/**
	 * 使用 fastjson 将一个列表中的对象转换为另一个类型的列表.
	 *
	 * @param sourceList  源对象列表
	 * @param targetClass 目标对象的类
	 * @param <S>         源对象的类型
	 * @param <T>         目标对象的类型
	 * @return 转换后的目标对象列表
	 */
	public static <S, T> List<T> toList(List<S> sourceList, Class<T> targetClass) {
		if (sourceList == null || sourceList.isEmpty()) {
			return new ArrayList<>();
		}
		return JSON.parseArray(JSON.toJSONString(sourceList), targetClass);
	}

	/**
	 * 将对象转成json字符串
	 * @param param 转换的源对象
	 * @return 转换后的字符串
	 */
	public static String toJsonString(Object param) {
		return JSON.toJSONString(param);
	}

	/**
	 * 将对象转成json字符串（别名方法）
	 * @param param 转换的源对象
	 * @return 转换后的字符串
	 */
	public static String toJson(Object param) {
		return JSON.toJSONString(param);
	}

	/**
	 * 将对象转成json字符串
	 */
	public static Map<String, Object> toMap(String jsonString) {
		return JSON.parseObject(jsonString, new TypeReference<Map<String, Object>>() {});
	}

	public static <T> T mapToObject(Map<String, Object> map, Class<T> targetClass) {
		if (map == null || map.isEmpty()) {
			return null;
		}
		return JSON.parseObject(JSON.toJSONString(map), targetClass);
	}

	/**
	 * 将json字符串转换成list
	 */
	public static <T> List<T> parseList(String jsonString, Class<T> clazz) {
		return JSON.parseArray(jsonString, clazz);
	}

}

