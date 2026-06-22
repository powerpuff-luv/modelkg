package com.arvdepresov.modelkg.service;

import com.arvdepresov.modelkg.entity.OntologyClass;
import com.arvdepresov.modelkg.entity.PropertyValue;
import com.arvdepresov.modelkg.util.PropertyMapper;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.jena.ontology.*;
import org.apache.jena.rdf.model.*;
import org.apache.jena.util.iterator.ExtendedIterator;
import org.apache.jena.vocabulary.RDFS;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Getter
public class OntoMathPROExtractor {

    private final OntModel ontModel;

    public OntoMathPROExtractor(String ontologyPath) {
        ontModel = ModelFactory.createOntologyModel(OntModelSpec.OWL_MEM);
        ontModel.read(ontologyPath, "RDF/XML");
        log.info("Онтология [{}] загружена", ontologyPath);
    }


    /// Полное извлечение концептов из онтологии
    public List<OntologyClass> extractAllClasses() {
        List<OntologyClass> result = new ArrayList<>();
        ExtendedIterator<OntClass> classes = ontModel.listClasses();
        while (classes.hasNext()) {
            OntClass ontClass = classes.next();
            String uri = ontClass.getURI();
            if (uri == null) continue;
            if (uri.startsWith("http://www.w3.org/2002/07/owl#") ||
                    uri.startsWith("http://www.w3.org/1999/02/22-rdf-syntax-ns#") ||
                    uri.startsWith("http://www.w3.org/2000/01/rdf-schema#")) {
                continue;
            }
            result.add(extractClass(ontClass));
        }
        return result;
    }


    /// Рекурсивное извлечение концептов из онтологии
    public List<OntologyClass> extractSubclassesRecursively(String classIri) {
        List<OntologyClass> resultList = new ArrayList<>();
        OntClass start = ontModel.getOntClass(classIri);
        if (start == null) return resultList;
        extractSubclasses(start, resultList);
        return resultList;
    }

    private void extractSubclasses(OntClass parent, List<OntologyClass> collector) {
        for (ExtendedIterator<OntClass> it = parent.listSubClasses(); it.hasNext(); ) {
            OntClass child = it.next();
            collector.add(extractClass(child));
            extractSubclasses(child, collector);
        }
    }



    private OntologyClass extractClass(OntClass ontClass) {
        OntologyClass resultObject = new OntologyClass(ontClass.getURI());

        // Метки
        ExtendedIterator<RDFNode> labels = ontClass.listPropertyValues(RDFS.label);
        while (labels.hasNext()) {
            RDFNode node = labels.next();
            if (node.isLiteral()) {
                Literal literal = node.asLiteral();
                String lang = literal.getLanguage();
                if (lang == null || lang.isEmpty()) lang = "und";
                resultObject.getLabels().computeIfAbsent(lang, k -> new ArrayList<>()).add(literal.getString());
            }
        }

        // Комментарии
        ExtendedIterator<RDFNode> comments = ontClass.listPropertyValues(RDFS.comment);
        while (comments.hasNext()) {
            RDFNode node = comments.next();
            if (node.isLiteral()) {
                Literal literal = node.asLiteral();
                String lang = literal.getLanguage();
                if (lang == null || lang.isEmpty()) lang = "und";
                resultObject.getComments().computeIfAbsent(lang, k -> new ArrayList<>()).add(literal.getString());
            }
        }

        // Родительские классы
        ExtendedIterator<OntClass> parents = ontClass.listSuperClasses();
        while (parents.hasNext()) {
            OntClass parent = parents.next();
            resultObject.getSubclasses().add(parent.getURI());
        }

        // Свойства
        ExtendedIterator<OntClass> equivs = ontClass.listEquivalentClasses();
        while (equivs.hasNext()) {
            OntClass equiv = equivs.next();
            if (equiv.isRestriction()) {
                Restriction restriction = equiv.asRestriction();
                OntProperty ontProperty = restriction.getOnProperty();
                if (ontProperty != null) {
                    String propertyName = PropertyMapper.getPropertyName(ontProperty.getLocalName());
                    RDFNode value = null;
                    if (restriction.isAllValuesFromRestriction()) {
                        AllValuesFromRestriction avf = restriction.as(AllValuesFromRestriction.class);
                        value = avf.getAllValuesFrom();
                    } else if (restriction.isSomeValuesFromRestriction()) {
                        SomeValuesFromRestriction svf = restriction.as(SomeValuesFromRestriction.class);
                        value = svf.getSomeValuesFrom();
                    } else if (restriction.isHasValueRestriction()) {
                        HasValueRestriction hvr = restriction.as(HasValueRestriction.class);
                        value = hvr.getHasValue();
                    }
                    if (value != null && value.isResource()) {
                        String valIRI = value.asResource().getURI();
                        resultObject.getProperties()
                                .computeIfAbsent(propertyName, k -> new ArrayList<>())
                                .add(new PropertyValue(valIRI, true, null));
                    }
                }
            }
        }

        resultObject.setIndividual(false);
        return resultObject;
    }
}