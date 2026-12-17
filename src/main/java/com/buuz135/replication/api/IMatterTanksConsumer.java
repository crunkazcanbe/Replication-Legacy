package com.buuz135.replication.api;

import java.util.List;

public interface IMatterTanksConsumer {
    List<? extends MatterTank> getTanks();

    int getPriority();
}
