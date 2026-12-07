package org.fuin.porelo.connections;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

class RuntimeDependenciesTest {

    // Harm: a program that ships this jar inside its own, an IDE plugin among them, gets a library
    // that clashes with its host's.
    @Test
    void atRunTimeTheLibraryDependsOnJSpecifyAlone() throws Exception {
        final Path pom = Path.of("pom.xml");
        assertThat(Files.isRegularFile(pom))
                .as("the module's pom is read from its folder")
                .isTrue();
        final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        final Document document = factory.newDocumentBuilder().parse(pom.toFile());

        final List<String> runtime = new ArrayList<>();
        final NodeList dependencies = document.getElementsByTagName("dependency");
        for (int i = 0; i < dependencies.getLength(); i++) {
            final Element dependency = (Element) dependencies.item(i);
            final String scope = text(dependency, "scope");
            if (scope.isEmpty() || scope.equals("compile") || scope.equals("runtime")) {
                runtime.add(text(dependency, "groupId") + ":" + text(dependency, "artifactId"));
            }
        }

        assertThat(runtime)
                .as("the dependencies a program gets with the jar")
                .containsExactly("org.jspecify:jspecify");
    }

    private static String text(final Element element, final String child) {
        final NodeList nodes = element.getElementsByTagName(child);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }
}
