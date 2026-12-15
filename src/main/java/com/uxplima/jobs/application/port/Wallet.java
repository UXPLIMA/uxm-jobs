package com.uxplima.jobs.application.port;

import java.util.UUID;

public interface Wallet {

    boolean available();

    double pay(UUID player, double amount);

    boolean charge(UUID player, String currency, double amount);

    double balance(UUID player, String currency);

    boolean canAfford(UUID player, String currency, double amount);
}
