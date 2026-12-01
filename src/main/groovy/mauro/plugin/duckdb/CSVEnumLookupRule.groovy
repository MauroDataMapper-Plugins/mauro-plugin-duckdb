package mauro.plugin.duckdb

import groovy.transform.CompileStatic

import java.util.regex.Pattern

/** A command-line enumeration lookup rule scoped to original CSV identifiers. */
@CompileStatic
class CSVEnumLookupRule {
    final Pattern schemaPattern
    final Pattern tablePattern
    final Pattern columnPattern
    final String displayColumn
    final String valueColumn
    final String lookupTable

    private CSVEnumLookupRule(Pattern schemaPattern, Pattern tablePattern, Pattern columnPattern,
                              String displayColumn, String valueColumn, String lookupTable) {
        this.schemaPattern = schemaPattern
        this.tablePattern = tablePattern
        this.columnPattern = columnPattern
        this.displayColumn = displayColumn
        this.valueColumn = valueColumn
        this.lookupTable = lookupTable
    }

    static List<CSVEnumLookupRule> parseAll(List<String> specifications) {
        List<CSVEnumLookupRule> parsed = []
        (specifications ?: []).each { String specification -> parsed << parse(specification) }
        parsed
    }

    static CSVEnumLookupRule parse(String specification) {
        int mappingSeparator = specification?.indexOf('=>') ?: -1
        if (mappingSeparator < 0) throw invalid(specification)

        String selectorText = specification.substring(0, mappingSeparator).trim()
        String mappingText = specification.substring(mappingSeparator + 2).trim()
        Map<String, Pattern> selectors = [:]
        int previousScopeOrder = -1
        splitSelectors(selectorText).each { String selector ->
            int separator = selector.indexOf('=')
            if (separator <= 0 || separator == selector.length() - 1) throw invalid(specification)
            String name = selector.substring(0, separator).trim().toLowerCase(Locale.ROOT)
            String expression = selector.substring(separator + 1).trim()
            if (!(name in ['schema', 'table', 'column']) || !expression || selectors.containsKey(name)) throw invalid(specification)
            int scopeOrder = ['schema', 'table', 'column'].indexOf(name)
            if (scopeOrder <= previousScopeOrder) throw invalid(specification)
            previousScopeOrder = scopeOrder
            try {
                selectors[name] = Pattern.compile(expression, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
            } catch (Exception exception) {
                throw new IllegalArgumentException("Invalid ${name} regular expression in enumeration lookup rule '${specification}': ${exception.message}", exception)
            }
        }

        List<String> mapping = mappingText.split(',', 3).collect { it.trim() } as List<String>
        if (!selectors.containsKey('column') || mapping.size() != 3 || mapping.any { !it }) throw invalid(specification)
        new CSVEnumLookupRule(selectors['schema'], selectors['table'], selectors['column'], mapping[0], mapping[1], mapping[2])
    }

    boolean matches(String schema, String table, String column) {
        matchesPattern(schemaPattern, schema) && matchesPattern(tablePattern, table) && matchesPattern(columnPattern, column)
    }

    private static boolean matchesPattern(Pattern pattern, String value) {
        pattern == null || (value != null && pattern.matcher(value).matches())
    }

    /** Split scopes on semicolons; an escaped semicolon remains part of its regex. */
    private static List<String> splitSelectors(String source) {
        if (!source) return []
        List<String> selectors = []
        StringBuilder current = new StringBuilder()
        boolean escaped = false
        for (int index = 0; index < source.length(); index++) {
            char character = source.charAt(index)
            if (character == ';' && !escaped) {
                selectors << current.toString().trim()
                current.setLength(0)
            } else {
                current.append(character)
            }
            if (character == '\\') escaped = !escaped
            else escaped = false
        }
        selectors << current.toString().trim()
        selectors
    }

    private static IllegalArgumentException invalid(String specification) {
        new IllegalArgumentException("Enumeration lookup rule must be [schema=<regex>;][table=<regex>;]column=<regex>=>display,value,schema.table or display,value,SELECT/WITH query: '${specification}'")
    }
}
