package com.duckcraftian.upf.fe.script;

@FunctionalInterface
public interface OpHandler {

    boolean execute(Process proc);

}