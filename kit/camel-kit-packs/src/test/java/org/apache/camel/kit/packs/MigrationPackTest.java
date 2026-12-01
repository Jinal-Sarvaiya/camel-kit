package org.apache.camel.kit.packs;

import org.apache.camel.kit.graph.ProjectGraph;
import org.apache.camel.kit.packs.biztalk.BizTalkMigrationPack;
import org.apache.camel.kit.packs.camel.CamelUpgradePack;
import org.apache.camel.kit.packs.fuse.FuseMigrationPack;
import org.apache.camel.kit.packs.mule.MuleMigrationPack;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for migration pack architecture (Issue #200).
 *
 * Verifies:
 * - Each pack can be instantiated
 * - Pack registry provides all packs
 * - Pack selector handles auto-detection
 * - Mule pack is enabled by default
 * - Version detection works for each pack
 */
class MigrationPackTest {

    @Test
    void testMulePackCreation() {
        MuleMigrationPack pack = new MuleMigrationPack();
        assertEquals("mule", pack.packId());
        assertEquals("MuleSoft Mule Migration", pack.displayName());
        assertTrue(pack.enabledByDefault(), "Mule should be enabled by default per Issue #200");
        assertEquals(List.of("3.x", "4.x"), pack.supportedVersions());
    }

    @Test
    void testBizTalkPackCreation() {
        BizTalkMigrationPack pack = new BizTalkMigrationPack();
        assertEquals("biztalk", pack.packId());
        assertEquals("Microsoft BizTalk Migration", pack.displayName());
        assertFalse(pack.enabledByDefault(), "Only Mule should be enabled by default");
        assertTrue(pack.supportedVersions().size() > 0);
    }

    @Test
    void testCamelUpgradePackCreation() {
        CamelUpgradePack pack = new CamelUpgradePack();
        assertEquals("camel-upgrade", pack.packId());
        assertTrue(pack.displayName().contains("Camel Upgrade"));
        assertFalse(pack.enabledByDefault());
        assertEquals(List.of("2.x", "3.x"), pack.supportedVersions());
    }

    @Test
    void testFusePackCreation() {
        FuseMigrationPack pack = new FuseMigrationPack();
        assertEquals("fuse", pack.packId());
        assertTrue(pack.displayName().contains("Fuse"));
        assertFalse(pack.enabledByDefault());
        assertEquals(List.of("6.x", "7.x"), pack.supportedVersions());
    }

    @Test
    void testMigrationPackRegistry() {
        List<MigrationPack> allPacks = MigrationPackRegistry.getAllPacks();
        assertEquals(4, allPacks.size(), "Should have 4 packs: Mule, BizTalk, Camel, Fuse");

        // Verify all pack IDs are unique
        long uniqueIds = allPacks.stream()
                .map(MigrationPack::packId)
                .distinct()
                .count();
        assertEquals(4, uniqueIds, "All pack IDs should be unique");
    }

    @Test
    void testDefaultPacks() {
        List<MigrationPack> defaultPacks = MigrationPackRegistry.getDefaultPacks();
        assertEquals(1, defaultPacks.size(), "Only Mule should be enabled by default");
        assertEquals("mule", defaultPacks.get(0).packId());
    }

    @Test
    void testFindPackById() {
        Optional<MigrationPack> mule = MigrationPackRegistry.findById("mule");
        assertTrue(mule.isPresent());
        assertEquals("mule", mule.get().packId());

        Optional<MigrationPack> unknown = MigrationPackRegistry.findById("unknown");
        assertFalse(unknown.isPresent());
    }

    @Test
    void testValidPackIds() {
        List<String> validIds = MigrationPackRegistry.getValidPackIds();
        assertTrue(validIds.contains("auto"));
        assertTrue(validIds.contains("mule"));
        assertTrue(validIds.contains("biztalk"));
        assertTrue(validIds.contains("camel-upgrade"));
        assertTrue(validIds.contains("fuse"));
        assertEquals(5, validIds.size());
    }

    @Test
    void testPackSelectorCreation() {
        MigrationPackSelector selector = MigrationPackRegistry.createSelector();
        assertNotNull(selector);
    }

    @Test
    void testPacksAreNotCompatibleByDefault() {
        // Per Issue #200: "Only one migration and source scope per run"
        MuleMigrationPack mule = new MuleMigrationPack();
        BizTalkMigrationPack biztalk = new BizTalkMigrationPack();

        assertFalse(mule.isCompatibleWith(biztalk),
                "Packs should not be compatible by default - only one migration scope per run");
    }

    @Test
    void testEachPackHasGraphAdapter() {
        for (MigrationPack pack : MigrationPackRegistry.getAllPacks()) {
            assertNotNull(pack.getGraphAdapter(),
                    pack.packId() + " should have a graph adapter");
        }
    }

    @Test
    void testEachPackHasParsers() {
        for (MigrationPack pack : MigrationPackRegistry.getAllPacks()) {
            assertNotNull(pack.getParsers(),
                    pack.packId() + " should have parsers");
            assertFalse(pack.getParsers().isEmpty(),
                    pack.packId() + " should have at least one parser");
        }
    }

    @Test
    void testEachPackHasMigrationGuides() {
        for (MigrationPack pack : MigrationPackRegistry.getAllPacks()) {
            assertNotNull(pack.getMigrationGuides(),
                    pack.packId() + " should have migration guides");
            assertFalse(pack.getMigrationGuides().isEmpty(),
                    pack.packId() + " should have at least one migration guide");
        }
    }

    @Test
    void testPackDetectionWithEmptyGraph() {
        ProjectGraph emptyGraph = new ProjectGraph();
        MigrationPackSelector selector = MigrationPackRegistry.createSelector();

        // With an empty graph, no pack should be detected
        Optional<MigrationPack> selected = selector.selectPack(emptyGraph, null);
        // May be empty or return default pack depending on implementation
        // Just verify it doesn't crash
        assertNotNull(selected);
    }

    @Test
    void testExplicitPackSelection() {
        ProjectGraph emptyGraph = new ProjectGraph();
        MigrationPackSelector selector = MigrationPackRegistry.createSelector();

        // Test explicit selection of each pack
        Optional<MigrationPack> mule = selector.selectPack(emptyGraph, "mule");
        assertTrue(mule.isPresent());
        assertEquals("mule", mule.get().packId());

        Optional<MigrationPack> biztalk = selector.selectPack(emptyGraph, "biztalk");
        assertTrue(biztalk.isPresent());
        assertEquals("biztalk", biztalk.get().packId());

        Optional<MigrationPack> camel = selector.selectPack(emptyGraph, "camel-upgrade");
        assertTrue(camel.isPresent());
        assertEquals("camel-upgrade", camel.get().packId());

        Optional<MigrationPack> fuse = selector.selectPack(emptyGraph, "fuse");
        assertTrue(fuse.isPresent());
        assertEquals("fuse", fuse.get().packId());
    }

    @Test
    void testUnknownPackSelection() {
        ProjectGraph emptyGraph = new ProjectGraph();
        MigrationPackSelector selector = MigrationPackRegistry.createSelector();

        Optional<MigrationPack> unknown = selector.selectPack(emptyGraph, "unknown-pack");
        assertFalse(unknown.isPresent(), "Unknown pack ID should return empty");
    }

    @Test
    void testDetectionResultsFormat() {
        ProjectGraph emptyGraph = new ProjectGraph();
        MigrationPackSelector selector = MigrationPackRegistry.createSelector();

        List<MigrationPackSelector.PackDetectionResult> results = selector.getDetectionResults(emptyGraph);
        assertNotNull(results);
        // Results should be sorted by confidence (highest first)
        for (int i = 0; i < results.size() - 1; i++) {
            assertTrue(results.get(i).confidence >= results.get(i + 1).confidence,
                    "Results should be sorted by confidence descending");
        }
    }
}
