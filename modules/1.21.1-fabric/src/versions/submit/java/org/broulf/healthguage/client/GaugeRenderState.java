package org.broulf.healthguage.client;

public interface GaugeRenderState {
    GaugeSample simpleHealthGauges$sample();

    void simpleHealthGauges$set(GaugeSample sample);
}
