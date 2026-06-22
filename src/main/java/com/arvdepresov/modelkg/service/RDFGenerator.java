package com.arvdepresov.modelkg.service;

import com.arvdepresov.modelkg.entity.OntologyClass;
import com.arvdepresov.modelkg.entity.PropertyValue;
import lombok.extern.slf4j.Slf4j;
import org.apache.jena.rdf.model.*;
import org.apache.jena.vocabulary.OWL;
import org.apache.jena.vocabulary.RDF;
import org.apache.jena.vocabulary.RDFS;

import java.io.FileOutputStream;
import java.util.List;

@Slf4j
public class RDFGenerator {
    private final String baseNamespace;
    private final Model modelkg;
    private static final Resource OWL_NAMED_INDIVIDUAL = ResourceFactory.createResource("http://www.w3.org/2002/07/owl#NamedIndividual");

    public RDFGenerator(String baseNamespace) {
        this.baseNamespace = baseNamespace;
        this.modelkg = ModelFactory.createDefaultModel();
        modelkg.setNsPrefix("mkg", baseNamespace);
        modelkg.setNsPrefix("rdf", RDF.getURI());
        modelkg.setNsPrefix("rdfs", RDFS.getURI());
        modelkg.setNsPrefix("owl", OWL.getURI());
    }

    public void exportToTurtle(List<OntologyClass> ontClasses, String filePath) {
        for (OntologyClass cls : ontClasses) {
            addOntologyClass(cls);
        }
        try (FileOutputStream out = new FileOutputStream(filePath)) {
            modelkg.write(out, "TURTLE");
        } catch (Exception e) {
            throw new RuntimeException("Ошибка записи Turtle-файла", e);
        }
    }

    public void addOntologyClass(OntologyClass ontClass) {
        Resource subject = modelkg.createResource(ontClass.getIri());

        if (ontClass.isIndividual()) {
            subject.addProperty(RDF.type, OWL_NAMED_INDIVIDUAL);
        } else {
            subject.addProperty(RDF.type, RDFS.Class);
        }

        // Метки
        ontClass.getLabels().forEach((lang, labels) ->
                labels.forEach(label -> subject.addProperty(RDFS.label, modelkg.createLiteral(label, lang))));

        // Комментарии
        ontClass.getComments().forEach((lang, comments) ->
                comments.forEach(comment -> subject.addProperty(RDFS.comment, modelkg.createLiteral(comment, lang))));

        // Подклассы
        if (!ontClass.isIndividual()) {
            ontClass.getSubclasses().forEach(parentIri ->
                    subject.addProperty(RDFS.subClassOf, modelkg.createResource(parentIri)));
        }

        // Свойства
        ontClass.getProperties().forEach((predicateIRI, values) -> {
            if ("rdf:type".equals(predicateIRI)) {
                for (PropertyValue pv : values) {
                    if (pv.isIRI()) {
                        subject.addProperty(RDF.type, modelkg.createResource(pv.getLexical()));
                    } else {
                        log.warn("rdf:type должно быть IRI, пропущено: {}", pv.getLexical());
                    }
                }
                return;
            }

            Property property;
            if (predicateIRI.startsWith("http://") || predicateIRI.startsWith("https://")) {
                property = modelkg.createProperty(predicateIRI);
            } else {
                property = modelkg.createProperty(baseNamespace + predicateIRI);
            }

            for (PropertyValue pv : values) {
                if (pv.isIRI()) {
                    subject.addProperty(property, modelkg.createResource(pv.getLexical()));
                } else {
                    Literal lit;
                    if (pv.getDatatypeURI() != null && !pv.getDatatypeURI().isEmpty()) {
                        lit = modelkg.createTypedLiteral(pv.getLexical(), pv.getDatatypeURI());
                    } else {
                        lit = modelkg.createLiteral(pv.getLexical());
                    }
                    subject.addProperty(property, lit);
                }
            }
        });
    }


}