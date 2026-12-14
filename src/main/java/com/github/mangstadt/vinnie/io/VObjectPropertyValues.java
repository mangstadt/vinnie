/*
 * MIT License
 * 
 * Copyright (c) 2016 Michael Angstadt
 * 
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.github.mangstadt.vinnie.io;

import static com.github.mangstadt.vinnie.Utils.NEWLINE;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.github.mangstadt.vinnie.LaciToken;

/**
 * Contains utility methods for parsing and writing property values.
 * @author Michael Angstadt
 */
public final class VObjectPropertyValues {
	/**
	 * <p>
	 * Unescapes all escaped characters in a property value. Escaped newlines
	 * are replaced with the local system's newline character sequence.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one\\,two\\;three\\nfour";
	 * String unescaped = VObjectPropertyValues.unescape(value);
	 * assertEquals("one,two;three\nfour", unescaped);
	 * </pre>
	 * 
	 * @param value the value to unescape
	 * @return the unescaped value
	 */
	public static String unescape(String value) {
		return unescape(value, 0, value.length());
	}

	/**
	 * Unescapes all escaped characters in a substring.
	 * @param string the entire string
	 * @param start the start index of the substring to unescape
	 * @param end the end index (exclusive) of the substring to unescape
	 * @return the unescaped substring
	 */
	private static String unescape(String string, int start, int end) {
		/*
		 * This lazily-created StringBuilder pattern is not encapsulated in a
		 * reusable class because doing so makes it about 6% slower.
		 */
		StringBuilder sb = null;
		boolean escaped = false;
		for (int i = start; i < end; i++) {
			char c = string.charAt(i);

			if (escaped) {
				escaped = false;

				if (sb == null) {
					sb = new StringBuilder(end - start);
					sb.append(string, start, i - 1);
				}

				if (c == 'n' || c == 'N') {
					sb.append(NEWLINE);
				} else {
					sb.append(c);
				}

				continue;
			}

			if (c == '\\') {
				escaped = true;
				continue;
			}

			if (sb != null) {
				sb.append(c);
			}
		}

		if (sb != null) {
			return sb.toString();
		}

		/*
		 * The "String#substring" method makes no guarantee that the same String
		 * object will be returned if the entire string length is passed into
		 * the method.
		 */
		if (start == 0 && end == string.length()) {
			return string;
		}

		return string.substring(start, end);
	}

	/**
	 * <p>
	 * Escapes all special characters within a property value. These characters
	 * are:
	 * </p>
	 * <ul>
	 * <li>backslashes ({@code \})</li>
	 * <li>commas ({@code ,})</li>
	 * <li>semi-colons ({@code ;})</li>
	 * </ul>
	 * <p>
	 * Newlines are not escaped by this method. They are automatically escaped
	 * by {@link VObjectWriter} when the data is serialized.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one,two;three\nfour";
	 * String escaped = VObjectPropertyValues.escape(value);
	 * assertEquals("one\\,two\\;three\nfour", escaped);
	 * </pre>
	 * 
	 * @param value the value to escape
	 * @return the escaped value
	 */
	public static String escape(String value) {
		StringBuilder sb = null;
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);

			if (c == '\\' || c == ',' || c == ';') {
				if (sb == null) {
					sb = new StringBuilder(value.length() * 2);
					sb.append(value, 0, i);
				}
				sb.append('\\');
			}

			if (sb != null) {
				sb.append(c);
			}
		}
		return (sb == null) ? value : sb.toString();
	}

	/**
	 * <p>
	 * Parses a "list" property value.
	 * </p>
	 * <p>
	 * List values contain multiple values separated by commas. The order that
	 * the values are in usually doesn't matter.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one,two\\,three";
	 * List&lt;String&gt; list = VObjectPropertyValues.parseList(value);
	 * assertEquals(Arrays.asList("one", "two,three"), list);
	 * </pre>
	 * 
	 * @param value the value to parse
	 * @return the parsed list
	 */
	public static List<String> parseList(String value) {
		return split(value, ',', -1);
	}

	/**
	 * <p>
	 * Generates a "list" property value.
	 * </p>
	 * <p>
	 * List values contain multiple values separated by commas. The order that
	 * the values are in usually doesn't matter.
	 * </p>
	 * <p>
	 * Each list item's {@code toString()} method is called to generate its
	 * string representation. If a list item is null, then "null" will be
	 * outputted.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * List&lt;String&gt; list = Arrays.asList("one", "two", null, "three,four");
	 * String value = VObjectPropertyValues.writeList(list);
	 * assertEquals("one,two,null,three\\,four", value);
	 * </pre>
	 * 
	 * @param values the values to write
	 * @return the list value string
	 */
	public static String writeList(Collection<?> values) {
		EscapingStringBuilder sb = new EscapingStringBuilder();

		boolean first = true;
		for (Object value : values) {
			if (!first) {
				sb.append(',');
			}

			if (value == null) {
				sb.append("null");
			} else {
				sb.escapeValue(value.toString());
			}

			first = false;
		}

		return sb.toString();
	}

	/**
	 * <p>
	 * Parses a "semi-structured" property value.
	 * </p>
	 * <p>
	 * Semi-structured values contain multiple values separate by semicolons.
	 * Unlike structured values, each value cannot have their own
	 * comma-delimited list of sub-values. The order that the values are in
	 * usually matters.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one;two\\;three,four";
	 * List&lt;String&gt; values = VObjectPropertyValues.parseSemiStructured(value);
	 * assertEquals(Arrays.asList("one", "two;three,four"), values);
	 * </pre>
	 * 
	 * @param value the value to parse
	 * @return the parsed values
	 */
	public static List<String> parseSemiStructured(String value) {
		return parseSemiStructured(value, -1);
	}

	/**
	 * <p>
	 * Parses a "semi-structured" property value.
	 * </p>
	 * <p>
	 * Semi-structured values contain multiple values separate by semicolons.
	 * Unlike structured values, each value cannot have their own
	 * comma-delimited list of sub-values. The order that the values are in
	 * usually matters.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one;two;three";
	 * List&lt;String&gt; values = VObjectPropertyValues.parseSemiStructured(value, 2);
	 * assertEquals(Arrays.asList("one", "two;three"), values);
	 * </pre>
	 * 
	 * @param value the value to parse
	 * @param limit the max number of items to parse
	 * @return the parsed values
	 */
	public static List<String> parseSemiStructured(String value, int limit) {
		return split(value, ';', limit);
	}

	/**
	 * <p>
	 * Writes a "semi-structured" property value.
	 * </p>
	 * <p>
	 * Semi-structured values contain multiple values separate by semicolons.
	 * Unlike structured values, each value cannot have their own
	 * comma-delimited list of sub-values. The order that the values are in
	 * usually matters.
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * List&lt;String&gt; list = Arrays.asList("one", null, "two;three", "");
	 * 
	 * String value = VObjectPropertyValues.writeSemiStructured(list, false);
	 * assertEquals("one;null;two\\;three", value);
	 * 
	 * value = VObjectPropertyValues.writeSemiStructured(list, true);
	 * assertEquals("one;null;two\\;three;", value);
	 * </pre>
	 * 
	 * @param values the values to write
	 * @param escapeCommas true to escape comma characters, false not to.
	 * Old-style syntax does not expect commas to be escaped in semi-structured
	 * values.
	 * @param includeTrailingSemicolons true to include the semicolon delimiters
	 * for empty values at the end of the values list, false to trim them
	 * @return the semi-structured value string
	 */
	public static String writeSemiStructured(List<?> values, boolean escapeCommas, boolean includeTrailingSemicolons) {
		EscapingStringBuilder sb = new EscapingStringBuilder();

		boolean first = true;
		for (Object value : values) {
			if (!first) {
				sb.append(';');
			}

			if (value == null) {
				sb.append("null");
			} else {
				String valueStr = value.toString();
				if (escapeCommas) {
					sb.escapeValue(valueStr);
				} else {
					sb.escapeValueNotCommas(valueStr);
				}
			}

			first = false;
		}

		if (!includeTrailingSemicolons) {
			sb.trimTrailingSemicolons();
		}

		return sb.toString();
	}

	/**
	 * <p>
	 * Parses a "structured" property value.
	 * </p>
	 * <p>
	 * Structured values are essentially 2-D arrays. They contain multiple
	 * components separated by semicolons, and each component can have multiple
	 * values separated by commas. The order that the components are in matters,
	 * but the order that each component's list of values are in usually doesn't
	 * matter.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one;two,three;four\\,five\\;six";
	 * List&lt;List&lt;String&gt;&gt; values = VObjectPropertyValues.parseStructured(value);
	 * assertEquals(Arrays.asList(
	 *   Arrays.asList("one"),
	 *   Arrays.asList("two", "three"),
	 *   Arrays.asList("four,five;six")
	 * ), values);
	 * </pre>
	 * @param value the value to parse
	 * @return the parsed values
	 */
	public static List<List<String>> parseStructured(String value) {
		if (value.isEmpty()) {
			return new ArrayList<>(0); //return a mutable list
		}

		List<List<String>> components = new ArrayList<>();
		List<String> curComponent = new ArrayList<>();
		components.add(curComponent);

		boolean escaped = false;
		int cursor = 0;
		for (int i = 0; i < value.length(); i++) {
			if (escaped) {
				escaped = false;
				continue;
			}

			char c = value.charAt(i);
			switch (c) {
			case ';':
				String v = unescape(value, cursor, i);
				if (curComponent.isEmpty() && v.isEmpty()) {
					/*
					 * If the component is empty, do not add an empty string to
					 * the list.
					 */
				} else {
					curComponent.add(v);
				}

				curComponent = new ArrayList<>();
				components.add(curComponent);
				cursor = i + 1;
				continue;
			case ',':
				v = unescape(value, cursor, i);
				curComponent.add(v);
				cursor = i + 1;
				continue;
			case '\\':
				escaped = true;
				continue;
			}
		}

		String v = unescape(value, cursor, value.length());
		if (curComponent.isEmpty() && v.isEmpty()) {
			/*
			 * If the component is empty, do not add an empty string to the
			 * list.
			 */
		} else {
			curComponent.add(v);
		}

		return components;
	}

	/**
	 * <p>
	 * Writes a "structured" property value.
	 * </p>
	 * <p>
	 * Structured values are essentially 2-D arrays. They contain multiple
	 * components separated by semicolons, and each component can have multiple
	 * values separated by commas. The order that the components are in matters,
	 * but the order that each component's list of values are in usually doesn't
	 * matter.
	 * </p>
	 * <p>
	 * The {@code toString()} method of each component value is called to
	 * generate its string representation. If a value is null, then "null" will
	 * be outputted.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * List&lt;List&lt;?&gt;&gt; values = Arrays.asList(
	 *   Arrays.asList("one"),
	 *   Arrays.asList("two", "three", null),
	 *   Arrays.asList("four,five;six"),
	 *   Arrays.asList()
	 * );
	 * 
	 * String value = VObjectPropertyValues.writeStructured(values, false);
	 * assertEquals("one;two,three,null;four\\,five\\;six", value);
	 * 
	 * value = VObjectPropertyValues.writeStructured(values, true);
	 * assertEquals("one;two,three,null;four\\,five\\;six;", value);
	 * </pre>
	 * @param components the components to write
	 * @param includeTrailingSemicolons true to include the semicolon delimiters
	 * for empty components at the end of the written value, false to trim them
	 * @return the structured value string
	 */
	public static String writeStructured(List<? extends List<?>> components, boolean includeTrailingSemicolons) {
		EscapingStringBuilder sb = new EscapingStringBuilder();
		boolean firstComponent = true;
		for (List<?> component : components) {
			if (!firstComponent) {
				sb.append(';');
			}

			boolean firstValue = true;
			for (Object value : component) {
				if (!firstValue) {
					sb.append(',');
				}

				if (value == null) {
					sb.append("null");
				} else {
					sb.escapeValue(value.toString());
				}

				firstValue = false;
			}

			firstComponent = false;
		}

		if (!includeTrailingSemicolons) {
			sb.trimTrailingSemicolons();
		}

		return sb.toString();
	}

	/**
	 * <p>
	 * Parses a "multimap" property value.
	 * </p>
	 * <p>
	 * Multimap values are collections of key/value pairs whose keys can be
	 * multi-valued. Keys are case-insensitive. Key/value pairs are separated by
	 * semicolons. Values are separated by commas.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one=two;THREE=four,five\\,six\\;seven";
	 * Map&lt;LaciString, List&lt;String&gt;&gt; multimap = VObjectPropertyValues.parseMultimap(value);
	 * Map&lt;LaciString, List&lt;String&gt;&gt; expected = new HashMap&lt;&gt;();
	 * expected.put(new LaciString("ONE"), Arrays.asList("two"));
	 * expected.put(new LaciString("THREE"), Arrays.asList("four", "five,six;seven"));
	 * assertEquals(expected, multimap);
	 * </pre>
	 * 
	 * @param value the value to parse
	 * @return the parsed values
	 */
	public static Map<LaciToken, List<String>> parseMultimap(String value) {
		if (value.isEmpty()) {
			return new HashMap<>(0); //return a mutable map
		}

		return new MultimapParser(value).parse();
	}

	private static class MultimapParser {
		private final String value;
		private final Map<LaciToken, List<String>> multimap = new LinkedHashMap<>();
		private LaciToken curName = null;
		private List<String> curValues = new ArrayList<>();
		private boolean escaped = false;
		private int cursor = 0;

		public MultimapParser(String value) {
			this.value = value;
		}

		public Map<LaciToken, List<String>> parse() {
			for (int i = 0; i < value.length(); i++) {
				if (escaped) {
					escaped = false;
					continue;
				}

				char c = value.charAt(i);

				switch (c) {
				case ';':
					handleSemicolon(i);
					break;
				case '=':
					handleEquals(i);
					break;
				case ',':
					handleComma(i);
					break;
				case '\\':
					escaped = true;
					break;
				}
			}

			handleEndValue(value.length());

			return multimap;
		}

		private void handleSemicolon(int i) {
			handleEndValue(i);

			curName = null;
			curValues = new ArrayList<>();
			cursor = i + 1;
		}

		private void handleEndValue(int i) {
			if (curName == null) {
				curName = new LaciToken(unescape(value, cursor, i));
			} else {
				curValues.add(unescape(value, cursor, i));
			}

			if (curName.length() > 0) {
				if (curValues.isEmpty()) {
					curValues.add("");
				}
				List<String> existing = multimap.get(curName);
				if (existing == null) {
					multimap.put(curName, curValues);
				} else {
					existing.addAll(curValues);
				}
			}
		}

		private void handleEquals(int i) {
			if (curName == null) {
				curName = new LaciToken(unescape(value, cursor, i));
				cursor = i + 1;
			}
		}

		private void handleComma(int i) {
			curValues.add(unescape(value, cursor, i));
			cursor = i + 1;
		}
	}

	/**
	 * <p>
	 * Writes a "multimap" property value.
	 * </p>
	 * <p>
	 * Multimap values are collections of key/value pairs whose keys can be
	 * multi-valued. Keys are case-insensitive. Key/value pairs are separated by
	 * semicolons. Values are separated by commas.
	 * </p>
	 * <p>
	 * Each value's {@code toString()} method is called to generate its string
	 * representation. If a value is null, then "null" will be outputted.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * Map&lt;LaciString, List&lt;?&gt;&gt; input = new LinkedHashMap&lt;&gt;();
	 * input.put(new LaciString("one"), Arrays.asList("two"));
	 * input.put(new LaciString("THREE"), Arrays.asList("four", "five,six;seven"));
	 * 
	 * String value = VObjectPropertyValues.writeMultimap(input);
	 * assertEquals("ONE=two;THREE=four,five\\,six\\;seven", value);
	 * </pre>
	 * 
	 * @param multimap the multimap to write
	 * @return the multimap value string
	 */
	public static String writeMultimap(Map<LaciToken, ? extends List<?>> multimap) {
		EscapingStringBuilder sb = new EscapingStringBuilder();
		boolean firstKey = true;
		for (Map.Entry<LaciToken, ? extends List<?>> entry : multimap.entrySet()) {
			if (!firstKey) {
				sb.append(';');
			}
			firstKey = false;

			String key = entry.getKey().toUpperCase();
			sb.escapeMultimapKey(key);

			List<?> values = entry.getValue();
			if (values.isEmpty()) {
				continue;
			}

			sb.append('=');

			boolean firstValue = true;
			for (Object value : values) {
				if (!firstValue) {
					sb.append(',');
				}

				if (value == null) {
					sb.append("null");
				} else {
					sb.escapeValue(value.toString());
				}

				firstValue = false;
			}
		}

		return sb.toString();
	}

	/**
	 * Splits a string.
	 * @param string the string to split
	 * @param delimiter the delimiter to split by
	 * @param limit the number of split values to parse or &lt; 1 to parse them
	 * all
	 * @return the split values
	 */
	private static List<String> split(String string, char delimiter, int limit) {
		if (string.isEmpty()) {
			return new ArrayList<>(0); //return a mutable list
		}

		List<String> list = (limit < 1) ? new ArrayList<>() : new ArrayList<>(limit);

		if (limit == 1) {
			String value = unescape(string);
			list.add(value);
			return list;
		}

		boolean escaped = false;
		int cursor = 0;
		for (int i = 0; i < string.length(); i++) {
			char ch = string.charAt(i);

			if (escaped) {
				escaped = false;
				continue;
			}

			if (ch == delimiter) {
				String value = unescape(string, cursor, i);
				list.add(value);

				cursor = i + 1;
				if (limit > 0 && list.size() == limit - 1) {
					break;
				}

				continue;
			}

			switch (ch) {
			case '\\':
				escaped = true;
				continue;
			}
		}

		String value = unescape(string, cursor, string.length());
		list.add(value);

		return list;
	}

	/**
	 * <p>
	 * Helper class for iterating over the values in a "semi-structured"
	 * property value.
	 * </p>
	 * <p>
	 * Semi-structured values contain multiple values separate by semicolons.
	 * Unlike structured values, each value cannot have their own
	 * comma-delimited list of sub-values. The order that the values are in
	 * usually matters.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one;two;;three";
	 * 
	 * SemiStructuredValueIterator it = new SemiStructuredValueIterator(value);
	 * assertEquals("one", it.next());
	 * assertEquals("two", it.next());
	 * assertNull(it.next());
	 * assertEquals("three", it.next());
	 * assertFalse(it.hasNext());
	 * 
	 * it = new SemiStructuredValueIterator(value, 2);
	 * assertEquals("one", it.next());
	 * assertEquals("two;;three", it.next());
	 * assertFalse(it.hasNext());
	 * </pre>
	 */
	public static class SemiStructuredValueIterator {
		private final Iterator<String> it;

		/**
		 * Constructs a new semi-structured value iterator.
		 * @param value the value to parse
		 */
		public SemiStructuredValueIterator(String value) {
			this(value, -1);
		}

		/**
		 * Constructs a new semi-structured value iterator.
		 * @param value the value to parse
		 * @param limit the number of values to parse, or -1 to parse all values
		 */
		public SemiStructuredValueIterator(String value, int limit) {
			it = parseSemiStructured(value, limit).iterator();
		}

		/**
		 * Gets the next value.
		 * @return the next value or null if the value is empty or null if there
		 * are no more values
		 */
		public String next() {
			if (!hasNext()) {
				return null;
			}

			String next = it.next();
			return next.isEmpty() ? null : next;
		}

		/**
		 * Determines if there are any more values left.
		 * @return true if there are more values, false if not
		 */
		public boolean hasNext() {
			return it.hasNext();
		}
	}

	/**
	 * <p>
	 * Helper class for building "semi-structured" property values.
	 * </p>
	 * <p>
	 * Semi-structured values contain multiple values separate by semicolons.
	 * Unlike structured values, each value cannot have their own
	 * comma-delimited list of sub-values. The order that the values are in
	 * usually matters.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * SemiStructuredValueBuilder b = new SemiStructuredValueBuilder();
	 * b.append("one").append(null).append("two").append("");
	 * assertEquals("one;;two;", b.build());
	 * assertEquals("one;;two", b.build(false));
	 * </pre>
	 */
	public static class SemiStructuredValueBuilder {
		private final List<Object> values = new ArrayList<>();

		/**
		 * Appends a value to the semi-structured value. The value's
		 * {@code toString()} method will be called to generate its string
		 * representation. If the value is null, then an empty string will be
		 * appended.
		 * @param value the value
		 * @return this
		 */
		public SemiStructuredValueBuilder append(Object value) {
			if (value == null) {
				value = "";
			}
			values.add(value);
			return this;
		}

		/**
		 * Builds the semi-structured value string.
		 * @param escapeCommas true to escape comma characters, false not to.
		 * Old-style syntax does not expect commas to be escaped in
		 * semi-structured values.
		 * @param includeTrailingSemicolons true to include the semicolon
		 * delimiters of empty values at the end of the value string, false to
		 * trim them
		 * @return the semi-structured value string
		 */
		public String build(boolean escapeCommas, boolean includeTrailingSemicolons) {
			return writeSemiStructured(values, escapeCommas, includeTrailingSemicolons);
		}
	}

	/**
	 * <p>
	 * Helper class for iterating over the values in a "structured" property
	 * value.
	 * </p>
	 * <p>
	 * Structured values are essentially 2-D arrays. They contain multiple
	 * components separated by semicolons, and each component can have multiple
	 * values separated by commas. The order that the components are in matters,
	 * but the order that each component's list of values are in usually doesn't
	 * matter.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * String value = "one;two,three;;;four";
	 * StructuredValueIterator it = new StructuredValueIterator(value);
	 * 
	 * assertEquals(Arrays.asList("one"), it.nextComponent());
	 * assertEquals(Arrays.asList("two", "three"), it.nextComponent());
	 * assertEquals(Arrays.asList(), it.nextComponent());
	 * assertNull(it.nextValue());
	 * assertEquals("four", it.nextValue());
	 * assertFalse(it.hasNext());
	 * </pre>
	 */
	public static class StructuredValueIterator {
		private final Iterator<List<String>> it;

		/**
		 * Constructs a new structured value iterator.
		 * @param string the structured value to parse
		 */
		public StructuredValueIterator(String string) {
			this(parseStructured(string));
		}

		/**
		 * Constructs a new structured value iterator.
		 * @param components the components to iterator over
		 */
		public StructuredValueIterator(List<List<String>> components) {
			it = components.iterator();
		}

		/**
		 * Gets the first value of the next component.
		 * @return the value or null if the component is empty or null if there
		 * are no more components
		 */
		public String nextValue() {
			if (!hasNext()) {
				return null;
			}

			List<String> list = it.next();
			return list.isEmpty() ? null : list.get(0);
		}

		/**
		 * Gets the next component.
		 * @return the next component or an empty list if there are no more
		 * components
		 */
		public List<String> nextComponent() {
			if (!hasNext()) {
				return new ArrayList<>(0); //should be mutable
			}

			return it.next();
		}

		public boolean hasNext() {
			return it.hasNext();
		}
	}

	/**
	 * <p>
	 * Helper class for building "structured" property values.
	 * </p>
	 * <p>
	 * Structured values are essentially 2-D arrays. They contain multiple
	 * components separated by semicolons, and each component can have multiple
	 * values separated by commas. The order that the components are in matters,
	 * but the order that each component's list of values are in usually doesn't
	 * matter.
	 * </p>
	 * <p>
	 * <b>Example:</b>
	 * </p>
	 * 
	 * <pre class="brush:java">
	 * StructuredValueBuilder b = new StructuredValueBuilder();
	 * b.append("one").append(Arrays.asList("two", "three")).append("");
	 * assertEquals("one;two,three;", b.build());
	 * assertEquals("one;two,three", b.build(false));
	 * </pre>
	 */
	public static class StructuredValueBuilder {
		private final List<List<?>> components = new ArrayList<>();

		/**
		 * Appends a single-valued component. The value's {@code toString()}
		 * method will be called to generate its string representation. If the
		 * value is null, then an empty component will be appended.
		 * @param value the value
		 * @return this
		 */
		public StructuredValueBuilder append(Object value) {
			List<Object> component = (value == null) ? Collections.emptyList() : Collections.singletonList(value);
			return append(component);
		}

		/**
		 * Appends a component. The {@code toString()} method of each component
		 * value will be called to generate its string representation. If a
		 * value is null, then "null" will be outputted.
		 * @param component the component
		 * @return this
		 */
		public StructuredValueBuilder append(List<?> component) {
			if (component == null) {
				component = Collections.emptyList();
			}
			components.add(component);
			return this;
		}

		/**
		 * Builds the structured value string. Trailing semicolon delimiters
		 * will not be trimmed.
		 * @return the structured value string
		 */
		public String build() {
			return build(true);
		}

		/**
		 * Builds the structured value string.
		 * @param includeTrailingSemicolons true to include the semicolon
		 * delimiters for empty components at the end of the value string, false
		 * to trim them
		 * @return the structured value string
		 */
		public String build(boolean includeTrailingSemicolons) {
			return writeStructured(components, includeTrailingSemicolons);
		}
	}

	private static class EscapingStringBuilder implements CharSequence {
		private final StringBuilder sb = new StringBuilder();

		public EscapingStringBuilder append(CharSequence string) {
			sb.append(string);
			return this;
		}

		public EscapingStringBuilder append(char c) {
			sb.append(c);
			return this;
		}

		/**
		 * Backslash-escapes all special characters within the given string.
		 * @param string the string
		 * @param specialChars the special characters
		 * @return this
		 */
		private EscapingStringBuilder escape(String string, String specialChars) {
			string.chars().forEach(i -> {
				if (specialChars.indexOf(i) >= 0) {
					sb.append('\\');
				}
				sb.append((char) i);
			});

			return this;
		}

		/**
		 * <p>
		 * Backslash-escapes these special characters:
		 * </p>
		 * <ul>
		 * <li>backslashes ({@code \})</li>
		 * <li>commas ({@code ,})</li>
		 * <li>semi-colons ({@code ;})</li>
		 * </ul>
		 * @param string the string to escape
		 * @return this
		 */
		public EscapingStringBuilder escapeValue(String string) {
			return escape(string, "\\;,");
		}

		/**
		 * <p>
		 * Backslash-escapes these special characters:
		 * </p>
		 * <ul>
		 * <li>backslashes ({@code \})</li>
		 * <li>semi-colons ({@code ;})</li>
		 * </ul>
		 * @param string the string to escape
		 * @return this
		 */
		public EscapingStringBuilder escapeValueNotCommas(String string) {
			return escape(string, "\\;");
		}

		/**
		 * <p>
		 * Backslash-escapes these special characters:
		 * </p>
		 * <ul>
		 * <li>backslashes ({@code \})</li>
		 * <li>commas ({@code ,})</li>
		 * <li>semi-colons ({@code ;})</li>
		 * <li>equals ({@code =})</li>
		 * </ul>
		 * @param string the string to escape
		 * @return this
		 */
		public EscapingStringBuilder escapeMultimapKey(String string) {
			return escape(string, "\\;,=");
		}

		/**
		 * Removes trailing semicolon characters.
		 * @return this
		 */
		public EscapingStringBuilder trimTrailingSemicolons() {
			int index = -1;
			for (int i = sb.length() - 1; i >= 0; i--) {
				char c = sb.charAt(i);
				if (c == ';') {
					continue;
				}

				boolean atTheEndOfTheString = (i == sb.length() - 1);
				boolean escapedSemicolonFound = (c == '\\' && !atTheEndOfTheString);
				if (escapedSemicolonFound) {
					/*
					 * Do not trim escaped semicolons, treat as normal
					 * characters.
					 */
					index = i + 1;
				} else {
					index = i;
				}

				break;
			}

			sb.setLength(index + 1);
			return this;
		}

		@Override
		public int length() {
			return sb.length();
		}

		@Override
		public char charAt(int index) {
			return sb.charAt(index);
		}

		@Override
		public CharSequence subSequence(int start, int end) {
			return sb.subSequence(start, end);
		}

		@Override
		public String toString() {
			return sb.toString();
		}
	}

	private VObjectPropertyValues() {
		//hide
	}
}
