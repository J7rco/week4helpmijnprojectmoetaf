package org.examples.startcode_v2;

import lombok.Getter;

public class DataExtractionParameter {
    private String parameter;
    private boolean required;

    public DataExtractionParameter(String parameter, boolean required){
        this.parameter = parameter;
        this.required = required;
    }

    public DataExtractionParameter(String parameter){
        this.parameter = parameter;
        this.required = false;
    }

    public String getParameter(){ return this.parameter; }

    public boolean getRequired() { return this.required; }
}
