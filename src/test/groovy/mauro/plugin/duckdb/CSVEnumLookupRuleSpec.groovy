package mauro.plugin.duckdb

import spock.lang.Specification

class CSVEnumLookupRuleSpec extends Specification {

    def 'parses column-only, table-and-column, and schema-table-column selectors'() {
        expect:
        CSVEnumLookupRule.parse('column=status_.*=>label,code,reference.status').matches('clinical', 'orders', 'STATUS_CODE')
        CSVEnumLookupRule.parse('table=orders;column=status_.*=>label,code,reference.status').matches('clinical', 'ORDERS', 'status_code')
        CSVEnumLookupRule.parse('schema=clinical;table=orders;column=status_.*=>label,code,reference.status')
            .matches('CLINICAL', 'ORDERS', 'STATUS_CODE')
    }

    def 'matches full identifiers case-insensitively and preserves query commas'() {
        when:
        CSVEnumLookupRule rule = CSVEnumLookupRule.parse(
            'schema=clinical;column=status_code=>display_name,code,SELECT display_name, code FROM ref.status WHERE active = 1')

        then:
        rule.matches('Clinical', 'orders', 'Status_Code')
        rule.lookupTable == 'SELECT display_name, code FROM ref.status WHERE active = 1'
        !rule.matches('Clinical', 'orders', 'other_status_code')
    }

    def 'allows a literal semicolon in a selector when escaped'() {
        expect:
        CSVEnumLookupRule.parse('schema=clinical\\;archive;column=status=>label,code,ref.status')
            .matches('clinical;archive', 'orders', 'status')
    }

    def 'parses repeated rules and uses the last matching rule'() {
        given:
        List<CSVEnumLookupRule> rules = CSVEnumLookupRule.parseAll([
            'column=.*_concept_id=>concept_name,concept_id,main.CONCEPT',
            'table=drug_exposure;column=drug_concept_id=>drug_name,drug_code,main.DRUGS'
        ])

        expect:
        rules.findAll { it.matches('main', 'drug_exposure', 'drug_concept_id') }.last().lookupTable == 'main.DRUGS'
        rules.findAll { it.matches('main', 'condition_occurrence', 'condition_concept_id') }.last().lookupTable == 'main.CONCEPT'
    }

    def 'rejects missing column selector, unknown scopes, out-of-order scopes, and malformed mappings'() {
        when:
        CSVEnumLookupRule.parse(specification)

        then:
        thrown(IllegalArgumentException)

        where:
        specification << [
            'table=orders=>label,code,ref.status',
            'catalog=clinical;column=status=>label,code,ref.status',
            'table=orders;schema=clinical;column=status=>label,code,ref.status',
            'column==>label,code,ref.status',
            'column=status=>label,code',
            'column=[=>label,code,ref.status'
        ]
    }
}
