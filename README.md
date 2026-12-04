## Usage

```
Usage: mauro-plugin-duckdb-csv [-hV] -s=<sourceFile> -o=<output> [-m=<modelName>]
       [--output-model-structure=<outputStructure>] [--metadata-namespace=<metadataNamespace>]
       [--include-schema=<includeSchemas>[,<includeSchemas>...]]... [--exclude-schema=<excludeSchemas>[,<excludeSchemas>...]]...
       [--included-tables=<includeTablesLike>[,<includeTablesLike>...]]... [--excluded-tables=<excludeTablesLike>[,<excludeTablesLike>...]]...
       [--included-columns=<includeColumnsLike>[,<includeColumnsLike>...]]... [--excluded-columns=<excludeColumnsLike>[,<excludeColumnsLike>...]]...
       [--enum-given-adornment=<enumGivenAdornment>[,<enumGivenAdornment>...]]... [--enum-lookup-rule=<enumLookupRuleSpecs>]...
       [--enum-lookup-source=<enumLookupSource>] [--yaml-config=<yamlConfig>] [--enum-ignore-column=<enumIgnoreColumn>[,<enumIgnoreColumn>...]]...
       [--enum-ignore-column-like=<enumIgnoreColumnLike>[,<enumIgnoreColumnLike>...]]... [--[no-]detect-enumerations] [--[no-]generate-summary-metadata]
       [--max-enumerations=<maxEnumerations>] [--[no-]detect-types] [--[no-]first-row-is-header] [--ignore-csv-errors] [--headers=<headers>]
       [--temp=<tempDirectory>] [--log-file=<logFile>] [--quiet] [--summary] [@<filename>...]
Catalogue CSV, TSV, PSV, or TAB extracts as Mauro data models.
      [@<filename>...]      One or more argument files containing options.
      --[no-]detect-enumerations
                            Detect enumeration columns (use
                              --no-detect-enumerations to disable).
      --[no-]detect-types   Infer column types from CSV values (use
                              --no-detect-types to import values as strings).
      --quiet               Suppress console log messages; file logging is
                              unaffected.
      --summary             Print an output summary, including when --quiet is
                              set.
      --enum-given-adornment=<enumGivenAdornment>[,<enumGivenAdornment>...]
                            Column suffixes that identify enumerations, e.g.
                              _IND.
      --enum-ignore-column=<enumIgnoreColumn>[,<enumIgnoreColumn>...]
                            Exact column names excluded from enumeration
                              detection.
      --enum-ignore-column-like=<enumIgnoreColumnLike>[,
        <enumIgnoreColumnLike>...]
                            Column-name fragments excluded from enumeration
                              detection.
      --enum-lookup-source=<enumLookupSource>
                            Directory treated as a global lookup DataModel,
                              searched before the current source DataModel.
      --enum-lookup-rule=<enumLookupRuleSpecs>
                            Repeatable [schema=<regex>;][table=<regex>;]
                              column=<regex>=>display,value,schema.table or
                              display,value,SELECT/WITH query mapping. Column
                              is required; selectors are case-insensitive full
                              name regular expressions.
      --exclude-schema=<excludeSchemas>[,<excludeSchemas>...]
                            Exclude directory names matching SQL LIKE
                              pattern(s), using % and _ wildcards.
      --excluded-columns=<excludeColumnsLike>[,<excludeColumnsLike>...]
                            Exclude column names matching SQL LIKE pattern(s),
                              using % and _ wildcards.
      --excluded-tables=<excludeTablesLike>[,<excludeTablesLike>...]
                            Exclude CSV table names matching SQL LIKE
                              pattern(s), using % and _ wildcards.
      --[no-]first-row-is-header
                            Treat the first row as column headers (use
                              --no-first-row-is-header otherwise).
      --[no-]generate-summary-metadata
                            Generate value distribution summaries (use
                              --no-generate-summary-metadata to disable).
      --ignore-csv-errors   Allow DuckDB to skip malformed rows after strict
                              CSV parsing attempts fail; emits a warning.
  -h, --help                Show this help message and exit.
      --headers=<headers>   Comma-separated replacement headers, used when the
                              first row is not a header.
      --include-schema=<includeSchemas>[,<includeSchemas>...]
                            Include directory names matching SQL LIKE
                              pattern(s), using % and _ wildcards.
      --included-columns=<includeColumnsLike>[,<includeColumnsLike>...]
                            Include column names matching SQL LIKE pattern(s),
                              using % and _ wildcards.
      --included-tables=<includeTablesLike>[,<includeTablesLike>...]
                            Include CSV table names matching SQL LIKE
                              pattern(s), using % and _ wildcards.
      --log-file=<logFile>  Append run logs to this file.
  -m, --model-name=<modelName>
                            Override the generated DataModel or VersionedFolder
                              label.
      --max-enumerations=<maxEnumerations>
                            Maximum distinct values for automatic enumeration
                              detection.
      --metadata-namespace=<metadataNamespace>
                            Override the stable DuckDB namespace used for
                              source and profiling metadata.
  -o, --output=<output>     Output JSON file.
      --output-model-structure=<outputStructure>
                            Output structure: DATA_MODEL (default) or
                              VERSIONED_FOLDER (immediate child directories
                              become DataModels).
  -s, --source=<sourceFile> Input CSV/TSV/PSV/TAB file, ZIP archive, or
                              directory tree.
      --temp=<tempDirectory>
                            Directory for all temporary and transitional files;
                              created if needed.
      --yaml-config=<yamlConfig>
                            SQL-style YAML rules for schema, table, and column
                              import policies.
  -V, --version             Print version information and exit.
```

Example using gradlew:

```bash
./gradlew run --args='-s csv_directory -o csv_datamodel.json'
```

### Enumeration lookup tables and YAML policies

Enumeration lookup tables can live in a separate directory, supplied with
`--enum-lookup-source`. That directory is treated as one global DataModel and
searched before the current source DataModel. A lookup table in the source is
still catalogued normally unless filtered out. In `VERSIONED_FOLDER` mode,
source fallback is scoped to the individual DataModel being catalogued.

Pass repeatable `--enum-lookup-rule` options to map source columns to their
lookup table. Rules use the same selectors as the SQL cataloguer:
`[schema=<regex>;][table=<regex>;]column=<regex>=>display,value,lookup`. The
column selector is required; schema and table are optional. Selectors are
case-insensitive regular expressions matched against complete original source
identifiers, and `\;` represents a literal semicolon in a selector. For CSV,
schema is the source directory name (`main` for files directly under the
DataModel), table is the original filename without its extension, and column is
the original CSV header. The lookup is a `schema.table` reference or a DuckDB
`SELECT`/`WITH` query. A query must return columns named (or aliased as) by the
rule's `value` and `display` fields. Later matching rules override earlier CLI
rules; YAML policies take precedence over CLI mappings.
For example, use `CONCEPT` for most concept IDs and `DRUGS` for drug IDs:

```bash
java -jar mauro-plugin-duckdb-cli.jar --source extracts --enum-lookup-source lookups --enum-lookup-rule 'column=.*_concept_id=>concept_name,concept_id,main.CONCEPT' --enum-lookup-rule 'column=(drug_concept_id|drug_source_concept_id)=>concept_name,concept_id,main.DRUGS' -o catalogue.json
```

For schema-, table-, or column-scoped policies, use `--yaml-config`. YAML rules
use case-insensitive regular expressions matched against complete names; later
rules override earlier options. A YAML lookup query runs against the global
lookup DataModel, and its code values are matched to the current source column.
For example:

```yaml
".*":
  orders:
    status_code:
      enumeration: true
      enumLookupEnabled: true
      enumLookupTable: "SELECT code, label FROM reference.status WHERE active = true"
      enumDisplayColumn: label
      enumCodeColumn: code
    patient_id:
      countIdentifier: true
      countLabel: patient identifier
```

Supported YAML options are `exclude`, `enumeration`,
`enumerationIfLowCardinalityHeuristic`, `enumLookupEnabled`,
`enumLookupTable`, `enumDisplayColumn`, `enumCodeColumn`, `countIdentifier`,
and `countLabel`. Use `$` at schema or table scope for defaults. With
`--summary`, the CLI reports whether lookup mappings were configured and used,
distinct codes checked, matched and unmatched codes, and lookup operation errors.
Unmatched codes are reported as warnings; missing lookup tables and failed
lookup queries fail the run.

### CSV catalogue fixtures

Checked-in CSV trees under `src/test/resources/csv-catalogues` mirror representative Oracle and SQL Server test schemas and include nested-directory, quoted-value, and headerless TSV cases. The CLI tests import these directories directly.

Try the SQL Server shaped catalogue with table and column selection:

```bash
./gradlew run --args='-s src/test/resources/csv-catalogues/sqlserver/metadata_simple --included-tables organisation --included-columns org_type -o /tmp/organisation.json'
```

Try the multi-model VersionedFolder fixture with explicit headers for the headerless TSV:

```bash
./gradlew run --args='-s src/test/resources/csv-catalogues/edge_cases --output-model-structure VERSIONED_FOLDER --included-tables headerless --no-first-row-is-header --headers code,value -o /tmp/edge-catalogue.json'
```

### Standalone command-line jar

Build a single jar containing the CLI and its runtime dependencies:

```bash
./gradlew clean shadowJar
```

The artifact is written to `build/libs/mauro-plugin-duckdb-cli-<version>-standalone.jar`. Copy that jar to the target machine and run it with Java 17 or later; the target machine does not need Gradle or network access:

```bash
java -jar mauro-plugin-duckdb-cli-<version>-standalone.jar --help
java -jar mauro-plugin-duckdb-cli-<version>-standalone.jar --source extracts -o catalogue.json
```

---

### Micronaut 4.5.0 Documentation

- [User Guide](https://docs.micronaut.io/4.5.0/guide/index.html)
- [API Reference](https://docs.micronaut.io/4.5.0/api/index.html)
- [Configuration Reference](https://docs.micronaut.io/4.5.0/guide/configurationreference.html)
- [Micronaut Guides](https://guides.micronaut.io/index.html)


- [Micronaut Gradle Plugin documentation](https://micronaut-projects.github.io/micronaut-gradle-plugin/latest/)
- [Shadow Gradle Plugin](https://plugins.gradle.org/plugin/com.github.johnrengelman.shadow)

### Feature serialization-jackson documentation

- [Micronaut Serialization Jackson Core documentation](https://micronaut-projects.github.io/micronaut-serialization/latest/guide/)


