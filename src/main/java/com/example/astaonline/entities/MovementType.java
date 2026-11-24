package com.example.astaonline.entities;

/**
 * Importi sempre positivi: il tipo dice cosa cambia.
 *
 * RICARICA  -> aumenta credito
 * BLOCCO    -> aumenta creditoBloccato
 * SBLOCCO   -> diminuisce creditoBloccato
 * ADDEBITO  -> diminuiscono credito e creditoBloccato (vincitore, alla chiusura)
 * ACCREDITO -> aumenta credito (venditore, alla chiusura)
 */
public enum MovementType {
    RICARICA,
    BLOCCO,
    SBLOCCO,
    ADDEBITO,
    ACCREDITO
}