package com.arvdepresov.modelkg.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PropertyValue {
    private String lexical;          // Строковое представление (IRI или literal)
    private boolean isIRI;           // true – IRI, false – literal
    private String datatypeURI;      // Для literal, например xsd:string, xsd:integer
}
