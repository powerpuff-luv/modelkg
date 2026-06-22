package com.arvdepresov.modelkg.util;

import lombok.extern.slf4j.Slf4j;
import java.util.HashMap;
import java.util.Map;

@Slf4j
public class PropertyMapper {
    private static final Map<String, String> propertyMap = new HashMap<>();

    public static String getPropertyName(String localName) {
        return propertyMap.getOrDefault(localName, localName);
    }

    static {
        // ---- Свойства OntoMathPRO ----
        propertyMap.put("P1", "defines");
        propertyMap.put("P2", "definedBy");
        propertyMap.put("P3", "belongsTo");
        propertyMap.put("P4", "contains");
        propertyMap.put("P5", "seeAlso");
        propertyMap.put("P6", "solves");
        propertyMap.put("P7", "solvedBy");

        // ---- Свойства MathAlgoDB ----
        propertyMap.put("solves", "solves");
        propertyMap.put("solvedBy", "solvedBy");
        propertyMap.put("analyzedIn", "analyzedIn");
        propertyMap.put("appliedIn", "appliedIn");
        propertyMap.put("applies", "applies");
        propertyMap.put("category", "category");
        propertyMap.put("componentOf", "componentOf");
        propertyMap.put("document-in", "documentIn");
        propertyMap.put("documentedIn", "documentedIn");
        propertyMap.put("documents", "documents");
        propertyMap.put("hasComponent", "hasComponent");
        propertyMap.put("hasIdentifier", "hasIdentifier");
        propertyMap.put("hasSubclass", "hasSubclass");
        propertyMap.put("implementedBy", "implementedBy");
        propertyMap.put("implements", "implements");
        propertyMap.put("instanceOf", "instanceOf");
        propertyMap.put("instantiates", "instantiates");
        propertyMap.put("inventedIn", "inventedIn");
        propertyMap.put("invents", "invents");
        propertyMap.put("relatedTo", "relatedTo");
        propertyMap.put("reviewedIn", "reviewedIn");
        propertyMap.put("reviews", "reviews");
        propertyMap.put("specializedBy", "specializedBy");
        propertyMap.put("specializes", "specializes");
        propertyMap.put("studiedIn", "studiedIn");
        propertyMap.put("studies", "studies");
        propertyMap.put("subclassOf", "subclassOf");
        propertyMap.put("usedIn", "usedIn");
        propertyMap.put("uses", "uses");
    }
}