package com.buuz135.replication.api;

import java.util.List;

public interface IMatterTanksSupplier {
    List<? extends MatterTank> getTanks();

    int getPriority();
}
