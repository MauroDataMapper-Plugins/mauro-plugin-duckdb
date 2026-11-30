package mauro.plugin.duckdb

class CSVRunSummary {
    String sourcePath
    String outputPath
    String outputStructure
    String lookupSourcePath
    boolean lookupTableConfigured
    List<Map<String, Object>> enumerationLookupDetails = []
    int filesCatalogued
    int modelsCatalogued
    int tablesCatalogued
    int columnsCatalogued
    Set<String> cataloguedModelIdentifiers = new LinkedHashSet<>()
    List<String> skippedFiles = []
    List<String> csvFilesReadIgnoringErrors = []
    List<String> omittedModels = []
    List<String> omittedDirectories = []
    List<String> warnings = []
    String error
    boolean catalogueWritten

    void registerEnumerationLookup(String identifier, String table, boolean enabled = true) {
        if (!identifier) return
        Map<String, Object> entry = enumerationLookupDetails.find { it.identifier == identifier }
        if (entry == null) {
            entry = [identifier: identifier, table: table ?: '(not specified)', enabled: enabled,
                     attempted: false, used: false, codesChecked: 0L, codesMatched: 0L,
                     codesUnmatched: 0L, operationFailures: 0, errors: []]
            enumerationLookupDetails << entry
        } else {
            entry.table = table ?: entry.table
            entry.enabled = enabled
        }
    }

    void attemptEnumerationLookup(String identifier) {
        Map<String, Object> entry = enumerationLookupDetails.find { it.identifier == identifier }
        if (entry != null) entry.attempted = true
    }

    void recordEnumerationLookup(String identifier, long checked, long matched) {
        Map<String, Object> entry = enumerationLookupDetails.find { it.identifier == identifier }
        if (entry == null) return
        entry.attempted = true
        entry.used = true
        entry.codesChecked = checked
        entry.codesMatched = matched
        entry.codesUnmatched = Math.max(0L, checked - matched)
        if ((entry.codesUnmatched as long) > 0L) {
            String warning = "Enumeration lookup '${entry.table}' did not resolve ${entry.codesUnmatched} distinct source code(s) for ${identifier}."
            if (!warnings.contains(warning)) warnings << warning
        }
    }

    void failEnumerationLookup(String identifier, String message) {
        Map<String, Object> entry = enumerationLookupDetails.find { it.identifier == identifier }
        if (entry == null) return
        entry.attempted = true
        if (!entry.errors.contains(message)) {
            entry.errors << message
            entry.operationFailures = (entry.operationFailures as int) + 1
        }
    }

    boolean enumerationLookupAttempted() { enumerationLookupDetails.any { it.attempted } }
    boolean enumerationLookupUsed() { enumerationLookupDetails.any { it.used } }
    long enumerationLookupCodesChecked() { enumerationLookupDetails.inject(0L) { total, it -> total + (it.codesChecked as long) } }
    long enumerationLookupCodesMatched() { enumerationLookupDetails.inject(0L) { total, it -> total + (it.codesMatched as long) } }
    long enumerationLookupCodesUnmatched() { enumerationLookupDetails.inject(0L) { total, it -> total + (it.codesUnmatched as long) } }
    int enumerationLookupOperationFailures() { enumerationLookupDetails.inject(0) { total, it -> total + (it.operationFailures as int) } }

    String status() {
        if (error) return 'FAILED'
        if (!catalogueWritten && tablesCatalogued == 0) return 'EMPTY (no catalogue written)'
        if (warnings) return 'COMPLETED WITH WARNINGS'
        skippedFiles ? 'SUCCESS WITH SKIPS' : 'SUCCESS'
    }
}
