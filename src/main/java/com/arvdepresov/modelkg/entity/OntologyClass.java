package com.arvdepresov.modelkg.entity;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class OntologyClass {

    private String iri;
    private boolean isIndividual;
    private Map<String, List<String>> labels;
    private Map<String, List<String>> comments;
    private List<String> subclasses;
    private Map<String, List<PropertyValue>> properties;


    public OntologyClass(String iri) {
        this.iri = iri;
        this.labels = new HashMap<>();
        this.comments = new HashMap<>();
        this.subclasses = new ArrayList<>();
        this.properties = new HashMap<>();
        this.isIndividual = false;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("OntologyClass(\n");
        String indent1 = "    ";            // Отступ для полей класса (4 пробела)
        String indent2 = "        ";        // Отступ для ключей внутри Map (8 пробелов)

        sb.append(indent1).append("iri=").append(iri).append(",\n");

        sb.append(indent1).append("isIndividual=").append(isIndividual).append(",\n");

        sb.append(indent1).append("labels=");
        sb.append(formatMap(labels, indent2, indent1)).append(",\n");

        sb.append(indent1).append("comments=");
        sb.append(formatMap(comments, indent2, indent1)).append(",\n");

        sb.append(indent1).append("subclasses=");
        sb.append(formatList(subclasses, indent2, indent1)).append(",\n");

        sb.append(indent1).append("properties=");
        sb.append(formatMap(properties, indent2, indent1)).append("\n");

        sb.append(")");
        return sb.toString();
    }


    private String formatList(List<?> list, String indentForElements, String indentForClosing) {
        if (list == null || list.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        for (int i = 0; i < list.size(); i++) {
            Object elem = list.get(i);
            sb.append(indentForElements);
            sb.append(elem == null ? "null" : elem.toString());
            if (i < list.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append(indentForClosing).append("]");
        return sb.toString();
    }


    private String formatMap(Map<String, ?> map, String indentForKey, String indentForClosing) {
        if (map == null || map.isEmpty()) {
            return "{}";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        int i = 0;
        for (Map.Entry<String, ?> entry : map.entrySet()) {
            sb.append(indentForKey).append(entry.getKey()).append("=");
            Object value = entry.getValue();
            if (value instanceof List) {
                sb.append(formatList((List<?>) value, indentForKey + "    ", indentForKey));
            } else {
                sb.append(value == null ? "null" : value.toString());
            }
            if (i < map.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
            i++;
        }
        sb.append(indentForClosing).append("}");
        return sb.toString();
    }


}