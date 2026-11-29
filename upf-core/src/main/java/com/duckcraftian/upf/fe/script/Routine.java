package com.duckcraftian.upf.fe.script;

@FunctionalInterface
public interface Routine {

    int run(Process proc, int arg);

}