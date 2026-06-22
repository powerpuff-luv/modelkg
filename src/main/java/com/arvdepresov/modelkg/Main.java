package com.arvdepresov.modelkg;

import com.arvdepresov.modelkg.entity.OntologyClass;
import com.arvdepresov.modelkg.service.MathAlgoDBExtractor;
import com.arvdepresov.modelkg.service.OntoMathPROExtractor;
import com.arvdepresov.modelkg.service.RDFGenerator;
import com.arvdepresov.modelkg.service.VirtuosoUploader;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        // Извлечение классов из OntoMathPRO
        OntoMathPROExtractor ontoMathPROExtractor = new OntoMathPROExtractor("src/main/resources/OntoMathPRO/ontomathpro.rdf");
        List<OntologyClass> ompClasses = ontoMathPROExtractor.extractAllClasses();

        // Извлечение индивидов из MathAlgoDB
        MathAlgoDBExtractor mathAlgoDBExtractor = new MathAlgoDBExtractor("src/main/resources/MathAlgoDB/mathalgodb.rdf", ompClasses);
        List<OntologyClass> madbIndividuals = mathAlgoDBExtractor.extractIndividuals("model");

        // Объединение (классы + индивиды)
        List<OntologyClass> ontClasses = new java.util.ArrayList<>();
        ontClasses.addAll(ompClasses);
        ontClasses.addAll(madbIndividuals);

        // Генерация RDF и экспорт в Turtle (одним методом)
        RDFGenerator generator = new RDFGenerator("http://arvdepresov.com/modelkg#");
        generator.exportToTurtle(ontClasses, "output/model_knowledge_graph.ttl");

        // Загрузка в Virtuoso
        VirtuosoUploader.uploadTurtle(
                "output/model_knowledge_graph.ttl",
                "http://arvdepresov.com/modelkg",
                "http://localhost:8890/sparql-graph-crud-auth",
                "dba",
                "dba"
        );
    }
}