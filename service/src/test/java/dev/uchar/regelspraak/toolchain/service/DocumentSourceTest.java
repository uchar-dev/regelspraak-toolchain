package dev.uchar.regelspraak.toolchain.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import dev.uchar.regelspraak.model.RegelSpraakModel;
import dev.uchar.regelspraak.resolver.Resolver;
import dev.uchar.regelspraak.toolchain.engine.UcharBuild;
import dev.uchar.regelspraak.toolchain.service.http.ServiceHttp;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The service over a {@code uchar-ir-v1} document instead of RegelSpraak sources, and the request forms it maps as
 * uchar's replay maps a case: a role written by its name, an enumeration value spelled otherwise than declared, an
 * inconsistency with its subject. The documents are goldens of uchar's corpus (the submodule).
 */
class DocumentSourceTest {

    private static final Path CORPUS = TokaSource.REPO.resolve("uchar/corpus/golden");

    private static String document(String golden) throws IOException {
        return Files.readString(CORPUS.resolve(golden).resolve("ir.json"));
    }

    private static String descriptor(String scope, String input, String output) {
        return "{ \"service\": {\"name\":\"document\",\"version\":\"1\"}, \"entrypoints\": [ { \"name\":\"e\","
                + "\"path\":\"e\", \"scope\": {\"ruleNames\": [" + scope + "]}, \"input\": [" + input + "],"
                + " \"output\": [" + output + "] } ], \"parameters\": {} }";
    }

    private static JsonNode request(String json) throws IOException {
        return DescriptorLoader.MAPPER.readTree(json);
    }

    private static JsonNode instance(ObjectNode answer, String id) {
        for (JsonNode i : answer.get("instances")) if (id.equals(i.get("id").asText())) return i;
        throw new AssertionError("geen instantie " + id + " in " + answer);
    }

    @Test
    void a_document_is_served_and_a_role_comes_as_uchar_replay_sets_it() throws IOException {
        // The Berging names its bergers under the written role 'bergers', to-many from the Berging, whose storage
        // is the far end's field: uchar's replay writes it through the sister role, and so does the service now.
        // Until then the service refused two targets on a role it read as to-one.
        DecisionCore core = DecisionCore.buildFromDocument(
                descriptor("\"verdeeld aandeel van een berging\"", "\"Berging\"", "\"Berging.verdeeld aandeel\""),
                document("jutterswet-aandelensom"), CoreConfig.strict(), getClass().getClassLoader(), null);
        ObjectNode answer = core.process("e", request("""
            { "instances": [
                { "type": "Berging", "id": "B1", "roles": { "bergers": ["G1", "G2"] } },
                { "type": "Berger", "id": "G1", "attributes": { "gewichtsaandeel": 45 } },
                { "type": "Berger", "id": "G2", "attributes": { "gewichtsaandeel": 30 } } ] }"""));
        assertEquals(0, new java.math.BigDecimal("75").compareTo(
                instance(answer, "B1").get("attributes").get("verdeeld aandeel").decimalValue()), answer.toString());
    }

    @Test
    void a_scope_that_does_not_carry_the_whole_document_refuses_the_start() {
        // a document without its source has no model to drop forms from, so it is served whole
        ServiceError f = assertThrows(ServiceError.class, () -> DecisionCore.buildFromDocument(
                descriptor("\"penninggerechtigd tenzij uitgesloten\"", "\"Jutter\"", "\"Jutter:penninggerechtigd\""),
                document("jutterswet-uitsluiting-rgs"), CoreConfig.withMarkers(), getClass().getClassLoader(), null));
        assertEquals(Violation.Kind.MALFORMED, f.violations().get(0).kind(), f.getMessage());
        assertTrue(f.getMessage().contains("heel gediend") && f.getMessage().contains("uitsluiting van het penningrecht"),
                f.getMessage());
    }

    @Test
    void a_document_that_uchar_loader_refuses_does_not_carry_uchar() {
        ServiceError f = assertThrows(ServiceError.class, () -> DecisionCore.buildFromDocument(
                descriptor("\"x\"", "", ""), document("jutterswet-kinderdeler"), CoreConfig.withMarkers(),
                getClass().getClassLoader(), null));
        assertEquals(1, f.violations().size(), f.getMessage());
        assertEquals(Violation.Kind.MARKER, f.violations().get(0).kind(), f.getMessage());
        assertTrue(f.getMessage().contains("loader:"), f.getMessage());
    }

    @Test
    void an_enumeration_value_is_compared_as_uchar_compares_declared_names() throws IOException {
        // "Beschadigd" names the declared "beschadigd" (uchar's Namen.norm); the request's spelling is kept, as
        // uchar's replay keeps a case's, and the rules read it alike
        DecisionCore core = DecisionCore.buildFromDocument(descriptor(
                "\"veilbaarheid naar staat\", \"afkeuring naar staat\", \"oordeel volgt de staat\","
                        + " \"stempel voor een veilbare vondst\"", "\"Vondst\"",
                "\"Vondst:veilbaar\", \"Vondst:afgekeurd\""),
                document("jutterswet-keurstaat"), CoreConfig.strict(), getClass().getClassLoader(), null);
        ObjectNode answer = core.process("e", request("""
            { "instances": [ { "type": "Vondst", "id": "V1", "attributes": { "staat": "Beschadigd" } } ] }"""));
        JsonNode characteristics = instance(answer, "V1").get("characteristics");
        assertTrue(characteristics.get("afgekeurd").asBoolean(), answer.toString());
        assertFalse(characteristics.get("veilbaar").asBoolean(), answer.toString());

        ServiceError f = assertThrows(ServiceError.class, () -> core.process("e", request("""
            { "instances": [ { "type": "Vondst", "id": "V1", "attributes": { "staat": "verdwenen" } } ] }""")));
        assertEquals(Violation.Kind.UNKNOWN_ENUM_VALUE, f.violations().get(0).kind(), f.getMessage());
    }

    @Test
    void an_inconsistency_names_its_subject() throws IOException {
        String source = """
            Objecttype de Vlucht (mv: Vluchten)
                de vertrekcode Tekst;
                de bestemmingscode Tekst;
            Regel geen rondvlucht
            geldig altijd
            De vertrekcode van een Vlucht moet ongelijk zijn aan de bestemmingscode van de Vlucht.
            """;
        DecisionCore core = DecisionCore.assemble(descriptor("\"geen rondvlucht\"", "\"Vlucht\"", ""),
                Map.of("vlucht.rgs", source), CoreConfig.strict(), getClass().getClassLoader());
        ObjectNode answer = core.process("e", request("""
            { "instances": [
                { "type": "Vlucht", "id": "V1", "attributes": { "vertrekcode": "AMS", "bestemmingscode": "BRU" } },
                { "type": "Vlucht", "id": "V2", "attributes": { "vertrekcode": "AMS", "bestemmingscode": "AMS" } } ] }"""));
        assertEquals(1, answer.get("inconsistencies").size(), answer.toString());
        JsonNode detail = answer.get("inconsistencyDetails").get(0);
        assertEquals("V2", detail.get("subject").asText(), answer.toString());
        assertEquals(answer.get("inconsistencies").get(0).asText(), detail.get("rule").asText());
    }

    /** The berging of uchar's golden jutterswet-muntketen relates boten and vondsten, both roles to-many: uchar's input
     *  step reads such a relation as one link of the fact type, from whichever end the case writes it. Written from the
     *  Boot (the golden's case), from the Vondst and through {@code relations}, the request gives the golden's values. */
    @Test
    void a_relation_of_two_to_many_roles_is_input_from_either_end_and_through_relations() throws IOException {
        DecisionCore core = DecisionCore.buildFromDocument(
                descriptor("\"laagste muntgewicht\", \"totaal muntgewicht\"", "\"Jutter\"",
                        "\"Jutter.laagste muntgewicht\", \"Jutter.totaal muntgewicht\""),
                document("jutterswet-muntketen"), CoreConfig.strict(), getClass().getClassLoader(), null);
        String crews = """
                { "type": "Jutter", "id": "J1", "roles": { "gevoerde boten": ["B1", "B2"] } },
                { "type": "Jutter", "id": "J2", "roles": { "gevoerde boten": ["B3"] } },
                { "type": "Jutter", "id": "J3", "roles": { "gevoerde boten": ["B4", "B5"] } },""";
        String finds = """
                { "type": "Vondst", "id": "V1", "attributes": { "gewicht": 1.00 }%s },
                { "type": "Vondst", "id": "V2", "attributes": { "gewicht": 9.00 }%s },
                { "type": "Vondst", "id": "V3", "attributes": { "gewicht": 4.00 }%s },
                { "type": "Vondst", "id": "V4", "attributes": { "gewicht": 2.00 }%s },
                { "type": "Munt", "id": "M1", "attributes": { "gewicht": 7.00, "jaartal": 1650 }%s },
                { "type": "Munt", "id": "M2", "attributes": { "gewicht": 5.00, "jaartal": 1702 }%s },
                { "type": "Munt", "id": "M3", "attributes": { "gewicht": 3.00, "jaartal": 1799 }%s }""";
        String noRoles = finds.formatted("", "", "", "", "", "", "");
        ObjectNode fromTheBoot = core.process("e", request("{ \"instances\": [" + crews + """
                { "type": "Boot", "id": "B1", "roles": { "geborgen vondsten": ["V1", "M1"] } },
                { "type": "Boot", "id": "B2", "roles": { "geborgen vondsten": ["M2", "V2"] } },
                { "type": "Boot", "id": "B3", "roles": { "geborgen vondsten": ["V3"] } },
                { "type": "Boot", "id": "B4", "roles": { "geborgen vondsten": ["M3"] } },
                { "type": "Boot", "id": "B5", "roles": { "geborgen vondsten": ["M3", "V4"] } },""" + noRoles + "] }"));
        ObjectNode fromTheFind = core.process("e", request("{ \"instances\": [" + crews + """
                { "type": "Boot", "id": "B1" }, { "type": "Boot", "id": "B2" }, { "type": "Boot", "id": "B3" },
                { "type": "Boot", "id": "B4" }, { "type": "Boot", "id": "B5" },""" + finds.formatted(
                ", \"roles\": { \"bergende boten\": [\"B1\"] }", ", \"roles\": { \"bergende boten\": [\"B2\"] }",
                ", \"roles\": { \"bergende boten\": [\"B3\"] }", ", \"roles\": { \"bergende boten\": [\"B5\"] }",
                ", \"roles\": { \"bergende boten\": [\"B1\"] }", ", \"roles\": { \"bergende boten\": [\"B2\"] }",
                ", \"roles\": { \"bergende boten\": [\"B4\", \"B5\"] }") + "] }"));
        StringBuilder relations = new StringBuilder();
        for (String[] link : new String[][] {{"B1", "V1"}, {"B1", "M1"}, {"B2", "M2"}, {"B2", "V2"}, {"B3", "V3"},
                {"B4", "M3"}, {"B5", "M3"}, {"B5", "V4"}})
            relations.append(relations.isEmpty() ? "" : ", ").append("{ \"factType\": \"berging\", \"roles\": {"
                    + " \"bergende boot\": \"" + link[0] + "\", \"geborgen vondst\": \"" + link[1] + "\" } }");
        ObjectNode throughRelations = core.process("e", request("{ \"instances\": [" + crews + """
                { "type": "Boot", "id": "B1" }, { "type": "Boot", "id": "B2" }, { "type": "Boot", "id": "B3" },
                { "type": "Boot", "id": "B4" }, { "type": "Boot", "id": "B5" },""" + noRoles + "], \"relations\": ["
                + relations + "] }"));

        JsonNode j1 = instance(fromTheBoot, "J1").get("attributes");
        assertEquals(0, new java.math.BigDecimal("5.00").compareTo(j1.get("laagste muntgewicht").decimalValue()),
                fromTheBoot.toString());
        assertEquals(0, new java.math.BigDecimal("12.00").compareTo(j1.get("totaal muntgewicht").decimalValue()),
                fromTheBoot.toString());
        assertTrue(instance(fromTheBoot, "J2").get("attributes").get("laagste muntgewicht").isNull(),
                fromTheBoot.toString());
        assertEquals(fromTheBoot, fromTheFind);
        assertEquals(fromTheBoot, throughRelations);
    }

    /** Strips the optional presentation fields {@code ObjectType.animate}, {@code Characteristic.kind} and
     *  {@code RuleVersion.presentation} from a {@code uchar-ir-v1} document, as a non-RegelSpraak producer (Catala,
     *  F-logic) emits it. */
    private static String stripPresentationFields(String irJson) throws IOException {
        JsonNode tree = DescriptorLoader.MAPPER.readTree(irJson);
        for (JsonNode ot : tree.at("/model/objectTypes")) {
            ((ObjectNode) ot).remove("animate");
            for (JsonNode c : ot.path("characteristics")) ((ObjectNode) c).remove("kind");
        }
        for (JsonNode rule : tree.at("/rules/rules"))
            for (JsonNode v : rule.path("versions")) ((ObjectNode) v).remove("presentation");
        return DescriptorLoader.MAPPER.writeValueAsString(tree);
    }

    /** The service serves, explains and describes ({@code /info}, OpenAPI) a {@code uchar-ir-v1} document without
     *  {@code ObjectType.animate}, {@code Characteristic.kind} and {@code RuleVersion.presentation}, carrying all
     *  three {@code RuleVersion.kind} values ({@code attribute}, {@code characteristic}, {@code initialisation}). */
    @Test
    void a_document_without_optional_presentation_fields_is_served_and_explained() throws IOException {
        RegelSpraakModel model = Resolver.resolve("""
                Objecttype de Jutter (mv: Jutters) (bezield)
                    de grondslag Numeriek (geheel getal);
                    de toeslag Numeriek (geheel getal);
                    is meldplichtig kenmerk (bijvoeglijk);

                Regel standaard grondslag
                    geldig altijd
                        De grondslag van een Jutter moet geïnitialiseerd worden op 150.

                Regel meldplicht
                    geldig altijd
                        Een Jutter is meldplichtig indien zijn grondslag groter is dan 100.

                Regel toeslag bij meldplicht
                    geldig altijd
                        De toeslag van een Jutter moet berekend worden als zijn grondslag plus 25
                        indien hij meldplichtig is.
                """);
        assertTrue(model.errors().isEmpty(), () -> model.errors().toString());
        String stripped = stripPresentationFields(UcharBuild.document(model));

        // verify the wire carries none of the three optional presentation fields and keeps RuleVersion.kind
        JsonNode wire = DescriptorLoader.MAPPER.readTree(stripped);
        for (JsonNode ot : wire.at("/model/objectTypes")) {
            assertFalse(ot.has("animate"), stripped);
            for (JsonNode c : ot.path("characteristics")) assertFalse(c.has("kind"), stripped);
        }
        List<String> kinds = new ArrayList<>();
        for (JsonNode rule : wire.at("/rules/rules"))
            for (JsonNode v : rule.path("versions")) {
                assertFalse(v.has("presentation"), stripped);
                assertFalse(v.has("initialisation"), stripped);
                kinds.add(v.get("kind").asText());
            }
        assertEquals(Set.of("initialisation", "characteristic", "attribute"), Set.copyOf(kinds));

        DecisionCore core = DecisionCore.buildFromDocument(
                descriptor("\"standaard grondslag\", \"meldplicht\", \"toeslag bij meldplicht\"",
                        "\"Jutter\"", "\"Jutter.grondslag\", \"Jutter.toeslag\", \"Jutter:meldplichtig\""),
                stripped, CoreConfig.strict(), getClass().getClassLoader(), null);
        RequestOptions withExplanation = new RequestOptions(true, null, null, false, false, false, true, false);
        ObjectNode answer = core.process("e", request("""
                { "instances": [
                    { "type": "Jutter", "id": "J1" },
                    { "type": "Jutter", "id": "J2", "attributes": { "grondslag": 50 } } ] }"""), withExplanation);

        JsonNode j1 = instance(answer, "J1");
        assertEquals(0, new BigDecimal("150").compareTo(j1.get("attributes").get("grondslag").decimalValue()));
        assertEquals(0, new BigDecimal("175").compareTo(j1.get("attributes").get("toeslag").decimalValue()));
        assertTrue(j1.get("characteristics").get("meldplichtig").asBoolean());

        JsonNode j2 = instance(answer, "J2");
        assertEquals(0, new BigDecimal("50").compareTo(j2.get("attributes").get("grondslag").decimalValue()));
        assertTrue(j2.get("attributes").get("toeslag").isNull());
        assertFalse(j2.get("characteristics").get("meldplichtig").asBoolean());

        List<String> explanation = new ArrayList<>();
        answer.get("explanation").forEach(n -> explanation.add(n.asText()));
        assertEquals(explanation.size(), answer.get("explanationParts").size());
        assertTrue(explanation.stream().anyMatch(s -> s.equals(
                "J1 is meldplichtig, omdat zijn grondslag (150) is groter dan 100")), explanation.toString());
        assertTrue(explanation.stream().anyMatch(s -> s.equals(
                "J2 is niet meldplichtig, want niet geldt: zijn grondslag (50) is groter dan 100")),
                explanation.toString());
        assertTrue(explanation.stream().anyMatch(s -> s.contains("J1 heeft als toeslag 175")
                && s.contains("het onderwerp meldplichtig is")), explanation.toString());
        assertTrue(explanation.stream().anyMatch(s -> s.contains("J1 heeft als grondslag 150")
                && s.contains("omdat zijn grondslag in de invoer leeg was")), explanation.toString());

        assertNotNull(ServiceHttp.info(core).get("entrypoints"));
        assertNotNull(OpenApiEmitter.emit(core.descriptor(), core.model()).get("paths"));
    }

    /** A Catala golden with {@code PrioritizedDefaults} over a characteristic without {@code Characteristic.kind}, and
     *  a strict document with an open characteristic without {@code Characteristic.kind}, both answer and explain
     *  cleanly without NPE or missing-kind failure. */
    @Test
    void catala_defaults_and_strict_open_characteristic_without_kind_explain_cleanly() throws IOException {
        RequestOptions explained = new RequestOptions(true, null, null, false, false, false, true, false);
        DecisionCore catala = DecisionCore.buildFromDocument(
                descriptor("\"penninggerechtigd\"", "\"Penningrecht\"", "\"Penningrecht:penninggerechtigd\""),
                document("jutterswet-penningrecht-catala"), CoreConfig.strict(), getClass().getClassLoader(), null);
        ObjectNode catalaAnswer = catala.process("e", request("""
                { "instances": [
                    { "type": "Penningrecht", "id": "J", "attributes": { "aantal_aangemelde_vondsten": 12 } } ] }"""),
                explained);
        assertTrue(instance(catalaAnswer, "J").get("characteristics").get("penninggerechtigd").asBoolean(),
                catalaAnswer.toString());
        assertEquals(catalaAnswer.get("explanation").size(), catalaAnswer.get("explanationParts").size());
        assertTrue(catalaAnswer.get("explanation").toString().contains("J is penninggerechtigd"),
                catalaAnswer.toString());

        RegelSpraakModel strictModel = Resolver.resolve("""
                Afleiden uit leeg: nee

                Objecttype de Jutter (mv: Jutters) (bezield)
                    de waarde Numeriek (geheel getal);
                    is meldplichtig kenmerk (bijvoeglijk);
                    is uitkeringsgerechtigd kenmerk (bijvoeglijk);

                Regel meldplicht
                    geldig altijd
                        Een Jutter is meldplichtig indien zijn waarde groter is dan 100.

                Regel uitkering
                    geldig altijd
                        Een Jutter is uitkeringsgerechtigd indien hij meldplichtig is.
                """);
        assertTrue(strictModel.errors().isEmpty(), () -> strictModel.errors().toString());
        String strippedStrict = stripPresentationFields(UcharBuild.document(strictModel));
        DecisionCore strictCore = DecisionCore.buildFromDocument(
                descriptor("\"meldplicht\", \"uitkering\"", "\"Jutter\"",
                        "\"Jutter:meldplichtig\", \"Jutter:uitkeringsgerechtigd\""),
                strippedStrict, CoreConfig.strict(), getClass().getClassLoader(), null);
        RequestOptions strictOptions = new RequestOptions(true, null, null, false, false, false, true, true);
        ObjectNode strictAnswer = strictCore.process("e", request("""
                { "instances": [ { "type": "Jutter", "id": "J1" } ] }"""), strictOptions);

        JsonNode ch = instance(strictAnswer, "J1").get("characteristics");
        assertEquals("open", ch.get("meldplichtig").get("state").asText(), strictAnswer.toString());
        assertEquals("open", ch.get("uitkeringsgerechtigd").get("state").asText(), strictAnswer.toString());
        assertEquals(strictAnswer.get("explanation").size(), strictAnswer.get("explanationParts").size());
        List<String> strictExplanation = new ArrayList<>();
        strictAnswer.get("explanation").forEach(n -> strictExplanation.add(n.asText()));
        assertTrue(strictExplanation.stream().anyMatch(s -> s.contains("J1: of hij meldplichtig is, staat niet vast")),
                strictExplanation.toString());
        assertTrue(strictExplanation.stream().anyMatch(s -> s.contains(
                "J1: of hij uitkeringsgerechtigd is, staat niet vast")
                && s.contains("het staat niet vast of hij meldplichtig is")), strictExplanation.toString());
        assertNotNull(ServiceHttp.info(strictCore).get("completeInput"));
        assertNotNull(OpenApiEmitter.emit(strictCore.descriptor(), strictCore.model()).get("paths"));
    }
}
