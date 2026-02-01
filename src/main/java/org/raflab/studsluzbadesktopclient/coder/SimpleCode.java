package org.raflab.studsluzbadesktopclient.coder;

public class SimpleCode extends AbstractCode {
    public SimpleCode(String code) {
        super(code);
    }

    @Override
    public String getValue() {
        return getCode(); // FIX: ranije null
    }

    @Override
    public String toString() {
        return getCode();
    }
}
