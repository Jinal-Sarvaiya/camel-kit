package org.apache.camel.kit.graph.adapter.camel;

import java.util.Map;
import java.util.Optional;

import org.apache.camel.kit.graph.ProjectGraph;
import org.apache.camel.kit.graph.RuntimeDetector;
import org.apache.camel.kit.graph.model.*;

/**
 * Graph adapter for Apache Camel routes and components. Used by the Camel upgrade pack for 2.x→4.x and 3.x→4.x
 * migrations.
 */
public final class CamelGraphAdapter implements GraphTypeAdapter {
    public static final NodeType ROUTE = new NodeType("camel:route");
    public static final NodeType ENDPOINT = new NodeType("camel:endpoint");
    public static final NodeType PROCESSOR = new NodeType("camel:processor");
    public static final NodeType BEAN = new NodeType("camel:bean");
    public static final NodeType ROUTE_CONFIGURATION = new NodeType("camel:route-configuration");
    public static final EdgeType ROUTE_CONTAINS = new EdgeType("camel:route-contains");
    public static final EdgeType CALLS_ROUTE = new EdgeType("camel:calls-route");
    public static final EdgeType USES_BEAN = new EdgeType("camel:uses-bean");

    @Override
    public Map<String, NodeType> nodeTypes() {
        return Map.ofEntries(
                Map.entry("CAMEL_ROUTE", ROUTE),
                Map.entry("CAMEL_ENDPOINT", ENDPOINT),
                Map.entry("CAMEL_PROCESSOR", PROCESSOR),
                Map.entry("CAMEL_BEAN", BEAN),
                Map.entry("CAMEL_ROUTE_CONFIGURATION", ROUTE_CONFIGURATION));
    }

    @Override
    public Map<String, EdgeType> edgeTypes() {
        return Map.ofEntries(
                Map.entry("CAMEL_ROUTE_CONTAINS", ROUTE_CONTAINS),
                Map.entry("CAMEL_CALLS_ROUTE", CALLS_ROUTE),
                Map.entry("CAMEL_USES_BEAN", USES_BEAN));
    }

    @Override
    public int summaryOrder() {
        return 0; // Default order
    }

    @Override
    public Optional<String> summarize(ProjectGraph graph) {
        int routes = graph.findByType(ROUTE).size();
        if (routes > 0) {
            String camelVersion = RuntimeDetector.findArtifactVersion(graph, "org.apache.camel", "camel-core");
            if (camelVersion == null) {
                camelVersion = RuntimeDetector.findMavenProperty(graph, "camel.version");
            }
            return Optional.of("Apache Camel" + (camelVersion != null ? " " + camelVersion : "")
                               + " (" + routes + " routes)");
        }
        return Optional.empty();
    }
}
