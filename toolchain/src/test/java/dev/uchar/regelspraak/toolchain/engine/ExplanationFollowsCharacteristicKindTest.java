package dev.uchar.regelspraak.toolchain.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import dev.uchar.regelspraak.engine.ScenarioResult.Status;
import dev.uchar.regelspraak.model.RegelSpraakModel;
import dev.uchar.regelspraak.resolver.Resolver;
import dev.uchar.regelspraak.resolver.ScenarioResolver;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The explanation writes a characteristic with the verb RegelSpraak gives its kind (§3.5, the negations of Tabel 16):
 * adjectival "is (niet) X", possessive "heeft de X" or "heeft geen X", nominal "is een X" or "is geen X". That holds
 * for the sentence about an attributed or withheld characteristic and for a condition on one, the failing conjunct
 * included. The article of a present possessive characteristic is the one the rule text writes before its name, none
 * where it writes none; the model does not carry the declaration's article. In a vocabulary the name is the
 * designation and the verb stays the one of the declared kind.
 */
class ExplanationFollowsCharacteristicKindTest {

    private static final String DOCUMENT = """
            Vocabulaire cgm (taal: nl)

            Objecttype het Recht op uitkering (mv: Rechten op uitkering)
                het verzoek kenmerk (bezittelijk);
                de lopende uitkering kenmerk;
                is geschorst kenmerk (bijvoeglijk);
                de uitkeringsduur verstreken (cgm: Indicatie uitkeringsduur verstreken) kenmerk (bezittelijk);
                het recht op grond-van-de-wia (cgm: WIA-recht) kenmerk;
                is herleefbaar (cgm: HERLEEFBAAR) kenmerk (bijvoeglijk);
                het recht op uitkering kenmerk (bezittelijk);

            Regel uitkeringsduur verstreken
                geldig altijd
                    Een Recht op uitkering heeft de uitkeringsduur verstreken
                    indien hij aan alle volgende voorwaarden voldoet:
                    - hij heeft het verzoek
                    - hij is een lopende uitkering
                    - hij is geschorst.

            Regel recht op grond van de WIA
                geldig altijd
                    Een Recht op uitkering is een recht op grond-van-de-wia
                    indien hij aan alle volgende voorwaarden voldoet:
                    - hij heeft geen verzoek
                    - hij is geen lopende uitkering
                    - hij is niet geschorst.

            Regel herleefbaar
                geldig altijd
                    Een Recht op uitkering is herleefbaar
                    indien hij aan alle volgende voorwaarden voldoet:
                    - hij is een lopende uitkering
                    - hij is niet geschorst.

            Regel recht op uitkering
                geldig altijd
                    Een Recht op uitkering heeft recht op uitkering indien hij geschorst is.

            Scenario drie soorten
            Gegeven is de volgende situatie:
            een Recht op uitkering R1
            - heeft het verzoek
            - is een lopende uitkering
            - is geschorst
            een Recht op uitkering R2
            een Recht op uitkering R3
            - is een lopende uitkering
            Met als verwacht resultaat:
            - R1 heeft de uitkeringsduur verstreken
            - R1 is geen recht op grond-van-de-wia
            - R1 is niet herleefbaar
            - R1 heeft recht op uitkering
            - R2 heeft geen uitkeringsduur verstreken
            - R2 is een recht op grond-van-de-wia
            - R2 is niet herleefbaar
            - R2 heeft geen recht op uitkering
            - R3 is herleefbaar
            """;

    /** A check on a characteristic of another object, reached over a role. */
    private static final String DOCUMENT_ROLE = """
            Objecttype het Recht (mv: Rechten)
                is uitgesloten kenmerk (bijvoeglijk);

            Objecttype de Samenloop (mv: Samenlopen)
                het wia-recht kenmerk (bezittelijk);

            Feittype samenloop van een recht
                het recht Recht
                de samenloop Samenloop
            Eén recht heeft één samenloop

            Regel uitgesloten
                geldig altijd
                    Een Recht is uitgesloten indien de samenloop van het Recht een wia-recht heeft.

            Scenario samenloop
            Gegeven is de volgende situatie:
            een Recht R1
            - de samenloop is S1
            een Samenloop S1
            - heeft het wia-recht
            Met als verwacht resultaat:
            - R1 is uitgesloten
            """;

    /** A check over a role its declaration writes with "het", in a condition that holds on one object and not on
     *  another. */
    private static final String DOCUMENT_HET_ROLE = """
            Objecttype het Recht (mv: Rechten)
                de indicatie herleving kenmerk (bezittelijk);

            Objecttype de Uitkeringsperiode (mv: Uitkeringsperioden)
                is herleefd kenmerk (bijvoeglijk);

            Feittype uitkeringsperiode van een recht
                het recht Recht
                de uitkeringsperiode Uitkeringsperiode
            Eén recht heeft één uitkeringsperiode

            Regel herleefd
                geldig altijd
                    Een Uitkeringsperiode is herleefd
                    indien het recht van de Uitkeringsperiode de indicatie herleving heeft.

            Scenario het-woord
            Gegeven is de volgende situatie:
            een Recht R1
            - heeft de indicatie herleving
            - de uitkeringsperiode is P1
            een Recht R2
            - de uitkeringsperiode is P2
            een Uitkeringsperiode P1
            een Uitkeringsperiode P2
            Met als verwacht resultaat:
            - P1 is herleefd
            - P2 is niet herleefd
            """;

    private static List<String> explanation(String document, String vocabulary) {
        List<ScenarioRunner.Explained> u = ScenarioRunner.runWithExplanation(ScenarioResolver.resolve(document), vocabulary);
        assertEquals(1, u.size());
        assertEquals(Status.PASS, u.get(0).result().status(), () -> u.get(0).result().diagnostic());
        assertNull(u.get(0).explanationError(), u.get(0)::explanationError);
        return u.get(0).explanation();
    }

    @Test
    void the_verb_follows_the_kind() {
        assertEquals(List.of(
                "R1 heeft de uitkeringsduur verstreken, omdat het onderwerp het verzoek heeft en het onderwerp een"
                        + " lopende uitkering is en het onderwerp geschorst is",
                "R1 is geen recht op grond-van-de-wia, want niet geldt: het onderwerp geen verzoek heeft",
                "R1 is niet herleefbaar, want niet geldt: het onderwerp niet geschorst is",
                "R1 heeft recht op uitkering, omdat het onderwerp geschorst is",
                "R2 heeft geen uitkeringsduur verstreken, want niet geldt: het onderwerp het verzoek heeft",
                "R2 is een recht op grond-van-de-wia, omdat het onderwerp geen verzoek heeft en het onderwerp geen"
                        + " lopende uitkering is en het onderwerp niet geschorst is",
                "R2 is niet herleefbaar, want niet geldt: het onderwerp een lopende uitkering is",
                "R2 heeft geen recht op uitkering, want niet geldt: het onderwerp geschorst is",
                "R3 heeft geen uitkeringsduur verstreken, want niet geldt: het onderwerp het verzoek heeft",
                "R3 is geen recht op grond-van-de-wia, want niet geldt: het onderwerp geen lopende uitkering is",
                "R3 is herleefbaar, omdat het onderwerp een lopende uitkering is en het onderwerp niet geschorst is",
                "R3 heeft geen recht op uitkering, want niet geldt: het onderwerp geschorst is"),
                explanation(DOCUMENT, Naming.CANONICAL));
    }

    @Test
    void in_a_vocabulary_the_verb_that_is_of_the_kind_stays() {
        assertEquals(List.of(
                "R1 heeft de Indicatie uitkeringsduur verstreken, omdat het onderwerp het verzoek heeft en het"
                        + " onderwerp een lopende uitkering is en het onderwerp geschorst is",
                "R1 is geen WIA-recht, want niet geldt: het onderwerp geen verzoek heeft",
                "R1 is niet HERLEEFBAAR, want niet geldt: het onderwerp niet geschorst is",
                "R1 heeft recht op uitkering, omdat het onderwerp geschorst is",
                "R2 heeft geen Indicatie uitkeringsduur verstreken, want niet geldt: het onderwerp het verzoek heeft",
                "R2 is een WIA-recht, omdat het onderwerp geen verzoek heeft en het onderwerp geen lopende uitkering"
                        + " is en het onderwerp niet geschorst is",
                "R2 is niet HERLEEFBAAR, want niet geldt: het onderwerp een lopende uitkering is",
                "R2 heeft geen recht op uitkering, want niet geldt: het onderwerp geschorst is",
                "R3 heeft geen Indicatie uitkeringsduur verstreken, want niet geldt: het onderwerp het verzoek heeft",
                "R3 is geen WIA-recht, want niet geldt: het onderwerp geen lopende uitkering is",
                "R3 is HERLEEFBAAR, omdat het onderwerp een lopende uitkering is en het onderwerp niet geschorst is",
                "R3 heeft geen recht op uitkering, want niet geldt: het onderwerp geschorst is"),
                explanation(DOCUMENT, "cgm"));
    }

    /** The uitleg plays the IR document, whose check over a role carries its role binding beside the condition, not
     *  on it. Since card explanation-from-readings the uitleg names the check after that walk, the role and the kind of
     *  the characteristic on the object the role reaches, and its verdict is the engine's. Before, the characteristic
     *  was looked up on the subject, which has none of that name, and the condition stood as the rule writes it ("aan
     *  de voorwaarde \"de samenloop van het Recht een wia-recht heeft\" is voldaan"); before that, "het onderwerp
     *  wia-recht is". */
    @Test
    void without_kind_the_condition_stands_like_the_rule_writes_it() {
        assertEquals(List.of(
                "R1 is uitgesloten, omdat zijn samenloop een wia-recht heeft"),
                explanation(DOCUMENT_ROLE, Naming.CANONICAL));
    }

    /** The model uchar's loader reads carries no article of a role's declaration, so the uitleg names the role with
     *  "zijn", which fits a role declared with "het" as it fits one declared with "de". */
    @Test
    void a_role_declared_with_het_stands_after_zijn() {
        assertEquals(List.of(
                "P1 is herleefd, omdat zijn recht de indicatie herleving heeft",
                "P2 is niet herleefd, want niet geldt: zijn recht de indicatie herleving heeft"),
                explanation(DOCUMENT_HET_ROLE, Naming.CANONICAL));
    }

    /** A {@code uchar-ir-v1} document from a producer without grammatical presentation tags (such as Catala or
     *  F-logic) omits {@code ObjectType.animate}, {@code Characteristic.kind} and {@code RuleVersion.presentation}.
     *  The explanation renders a characteristic without {@code kind} with the neutral "is" / "is niet" predicate in
     *  both attribution sentences and conditions. */
    @Test
    void without_characteristic_kind_on_the_wire_the_explanation_uses_is_and_is_niet() throws Exception {
        RegelSpraakModel model = Resolver.resolve("""
                Objecttype de Jutter (mv: Jutters) (bezield)
                    de waarde Numeriek (geheel getal);
                    is meldplichtig kenmerk (bijvoeglijk);
                    het recht op vergoeding kenmerk (bezittelijk);

                Regel meldplicht
                    geldig altijd
                        Een Jutter is meldplichtig indien zijn waarde groter is dan 100.

                Regel vergoedingsrecht
                    geldig altijd
                        Een Jutter heeft het recht op vergoeding indien hij meldplichtig is.
                """);
        assertEquals(List.of(), model.errors());
        JsonNode tree = new ObjectMapper().readTree(UcharBuild.document(model));
        for (JsonNode ot : tree.at("/model/objectTypes")) {
            ((ObjectNode) ot).remove("animate");
            for (JsonNode c : ot.path("characteristics")) ((ObjectNode) c).remove("kind");
        }
        for (JsonNode rule : tree.at("/rules/rules"))
            for (JsonNode v : rule.path("versions")) ((ObjectNode) v).remove("presentation");

        ExplanationSession session = ExplanationSession.ofDocument(tree);
        Object j1 = session.newInstance("Jutter");
        j1.getClass().getMethod("setWaarde", java.math.BigDecimal.class).invoke(j1, new java.math.BigDecimal("150"));
        Object j2 = session.newInstance("Jutter");
        j2.getClass().getMethod("setWaarde", java.math.BigDecimal.class).invoke(j2, new java.math.BigDecimal("50"));
        Map<String, Object> beans = new LinkedHashMap<>();
        beans.put("J1", j1);
        beans.put("J2", j2);

        assertEquals(List.of(
                "J1 is meldplichtig, omdat zijn waarde (150) is groter dan 100",
                "J1 is recht op vergoeding, omdat het onderwerp meldplichtig is",
                "J2 is niet meldplichtig, want niet geldt: zijn waarde (50) is groter dan 100",
                "J2 is niet recht op vergoeding, want niet geldt: het onderwerp meldplichtig is"),
                session.explain(Naming.CANONICAL, "Jutter", beans));
    }
}
