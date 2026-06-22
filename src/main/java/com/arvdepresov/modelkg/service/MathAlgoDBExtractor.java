package com.arvdepresov.modelkg.service;

import com.arvdepresov.modelkg.entity.OntologyClass;
import com.arvdepresov.modelkg.entity.PropertyValue;
import com.arvdepresov.modelkg.util.PropertyMapper;
import com.arvdepresov.modelkg.util.TextNormalizer;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.similarity.LevenshteinDistance;
import org.apache.jena.ontology.Individual;
import org.apache.jena.ontology.OntModel;
import org.apache.jena.ontology.OntModelSpec;
import org.apache.jena.rdf.model.*;
import org.apache.jena.util.iterator.ExtendedIterator;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;

import java.util.*;

@Slf4j
public class MathAlgoDBExtractor {
    private final OntModel ontModel;
    private final List<OntologyClass> existingClasses;
    private final List<OntologyClass> resultGraph = new ArrayList<>();
    private static final double SIMILARITY_THRESHOLD = 0.9;
    private final LevenshteinDistance levenshtein = new LevenshteinDistance();


    public MathAlgoDBExtractor(String ontologyPath, List<OntologyClass> existingClasses) {
        this.existingClasses = existingClasses;
        ontModel = ModelFactory.createOntologyModel(OntModelSpec.OWL_MEM);
        ontModel.read(ontologyPath, "RDF/XML");
        log.info("Онтология [{}] загружена", ontologyPath);
    }

    public List<OntologyClass> extractIndividuals(String targetFragment) {
        ExtendedIterator<Individual> individuals = ontModel.listIndividuals();
        while (individuals.hasNext()) {
            Individual individual = individuals.next();
            boolean isRelevant = false;

            // 1. Проверка по типу
            ExtendedIterator<RDFNode> types = individual.listPropertyValues(RDF.type);
            while (types.hasNext()) {
                RDFNode typeNode = types.next();
                if (typeNode.isResource()) {
                    String localName = typeNode.asResource().getLocalName();
                    if (localName != null && localName.toLowerCase().contains(targetFragment.toLowerCase())) {
                        isRelevant = true;
                        break;
                    }
                }
            }

            // 2. Проверка по меткам
            if (!isRelevant) {
                Map<String, List<String>> labelsMap = getLabelsWithLangs(individual);
                for (List<String> labelList : labelsMap.values()) {
                    for (String label : labelList) {
                        if (label.toLowerCase().contains(targetFragment.toLowerCase())) {
                            isRelevant = true;
                            break;
                        }
                    }
                    if (isRelevant) break;
                }
            }

            // 3. Проверка по локальному имени
            if (!isRelevant && individual.getLocalName() != null) {
                if (individual.getLocalName().toLowerCase().contains(targetFragment.toLowerCase())) {
                    isRelevant = true;
                }
            }

            if (!isRelevant) continue;

            Map<String, List<String>> labelsMap = getLabelsWithLangs(individual);
            Map<String, List<PropertyValue>> properties = extractDetailedProperties(individual);
            matchAndAddDetailed(individual.getURI(), labelsMap, properties);
        }

        return resultGraph;
    }

    /// Извлечение всех меток индивида
    private Map<String, List<String>> getLabelsWithLangs(Individual individual) {
        Map<String, List<String>> result = new HashMap<>();
        ExtendedIterator<RDFNode> labels = individual.listPropertyValues(RDFS.label);
        while (labels.hasNext()) {
            RDFNode node = labels.next();
            if (node.isLiteral()) {
                Literal literal = node.asLiteral();
                String lang = literal.getLanguage();
                if (lang == null || lang.isEmpty()) lang = "en";
                result.computeIfAbsent(lang, k -> new ArrayList<>()).add(literal.getString());
            }
        }
        // Если нет rdfs:label, используем localName как label без языка
        if (result.isEmpty() && individual.getLocalName() != null) {
            result.computeIfAbsent("en", k -> new ArrayList<>()).add(individual.getLocalName());
        }
        return result;
    }

     /// Извлечение всех свойства индивида
    private Map<String, List<PropertyValue>> extractDetailedProperties(Individual individual) {
        Map<String, List<PropertyValue>> properties = new HashMap<>();

        // Фильтруемые типы (константы класса)
        Set<String> excludedTypes = Set.of(
                "http://www.w3.org/2002/07/owl#Thing",
                "http://www.w3.org/2000/01/rdf-schema#Resource",
                "https://mardi4nfdi.de/mathalgodb/0.1#all_objects"
        );

        // rdf:type с фильтрацией
        StmtIterator typeStmts = individual.listProperties(RDF.type);
        while (typeStmts.hasNext()) {
            Statement stmt = typeStmts.next();
            RDFNode object = stmt.getObject();
            if (object.isResource()) {
                String typeIRI = object.asResource().getURI();
                if (!excludedTypes.contains(typeIRI)) {
                    properties.computeIfAbsent("rdf:type", k -> new ArrayList<>())
                            .add(new PropertyValue(typeIRI, true, null));
                }
            }
        }

        // Остальные свойства
        StmtIterator stmts = individual.listProperties();
        while (stmts.hasNext()) {
            Statement stmt = stmts.next();
            Property predicate = stmt.getPredicate();
            String predicateLocal = predicate.getLocalName();
            if (predicateLocal == null) continue;

            Set<String> excluded = Set.of("type", "label", "comment", "category", "is_a");
            if (excluded.contains(predicateLocal)) continue;

            String targetPredicateIRI = PropertyMapper.getPropertyName(predicateLocal);

            RDFNode object = stmt.getObject();
            if (object.isResource()) {
                properties.computeIfAbsent(targetPredicateIRI, k -> new ArrayList<>())
                        .add(new PropertyValue(object.asResource().getURI(), true, null));
            } else if (object.isLiteral()) {
                Literal literal = object.asLiteral();
                properties.computeIfAbsent(targetPredicateIRI, k -> new ArrayList<>())
                        .add(new PropertyValue(literal.getString(), false, literal.getDatatypeURI()));
            }
        }
        return properties;
    }

    /// Связывание индивида с классами OntoMathPRO на основе схожести меток (Levenshtein)
    private void matchAndAddDetailed(String iri, Map<String, List<String>> labelsMap,
                                     Map<String, List<PropertyValue>> properties) {
        // Нормализация всех меток индивида
        List<String> normalizedLabels = new ArrayList<>();
        for (List<String> labelList : labelsMap.values()) {
            for (String label : labelList) {
                String norm = TextNormalizer.normalize(label);
                if (!norm.isEmpty()) normalizedLabels.add(norm);
            }
        }

        List<OntologyClass> matchedClasses = new ArrayList<>();

        // Поиск кандидатов среди существующих классов OntoMathPRO
        for (OntologyClass existingClass : existingClasses) {
            boolean found = false;
            for (Map.Entry<String, List<String>> labelEntry : existingClass.getLabels().entrySet()) {
                String lang = labelEntry.getKey();
                if (!"en".equals(lang) && !lang.isEmpty()) continue;
                List<String> existingLabelList = labelEntry.getValue();
                for (String existingLabel : existingLabelList) {
                    String normExisting = TextNormalizer.normalize(existingLabel);
                    if (normExisting.isEmpty()) continue;
                    for (String normLabel : normalizedLabels) {
                        if (normLabel.isEmpty()) continue;
                        int maxLen = Math.max(normExisting.length(), normLabel.length());
                        int dist = levenshtein.apply(normExisting, normLabel);
                        double similarity = 1.0 - (double) dist / maxLen;
                        if (similarity >= SIMILARITY_THRESHOLD) {
                            matchedClasses.add(existingClass);
                            found = true;
                            break;
                        }
                    }
                    if (found) break;
                }
                if (found) break;
            }
        }

        // Удаление дубликатов
        matchedClasses = new ArrayList<>(new LinkedHashSet<>(matchedClasses));

        if (!matchedClasses.isEmpty()) {
            // Добавление rdf:type для каждого кандидата
            for (OntologyClass cls : matchedClasses) {
                properties.computeIfAbsent("rdf:type", k -> new ArrayList<>())
                        .add(new PropertyValue(cls.getIri(), true, null));
            }
            // Сохранение всех IRI кандидатов в служебное свойство для экспертного анализа
            List<String> candidateIRIs = matchedClasses.stream().map(OntologyClass::getIri).toList();
            properties.computeIfAbsent("possibleMatch", k -> new ArrayList<>())
                    .add(new PropertyValue(String.join(" , ", candidateIRIs), false, null));
        }

        OntologyClass newIndividual = new OntologyClass(iri);
        newIndividual.setIndividual(true);
        for (Map.Entry<String, List<String>> entry : labelsMap.entrySet()) {
            newIndividual.getLabels().put(entry.getKey(), new ArrayList<>(entry.getValue()));
        }
        newIndividual.setProperties(properties);
        resultGraph.add(newIndividual);
    }
}