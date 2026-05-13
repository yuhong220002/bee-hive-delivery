package com.xiaoyi;

import io.micronaut.runtime.Micronaut;

public class XiaoyiGen2ServerApplication {
    public static void main(String[] args) {
        Micronaut.build(args)
            .eagerInitSingletons(true)
            .mainClass(XiaoyiGen2ServerApplication.class)
            .start();
    }
}
