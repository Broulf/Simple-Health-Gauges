package org.broulf.healthguage.client;

public interface GaugeRenderState {
    GaugeSample simpleHealthGauges$sample();

    void simpleHealthGauges$set(GaugeSample sample, boolean score, boolean extraEars);

    boolean simpleHealthGauges$score();

    boolean simpleHealthGauges$extraEars();
}
