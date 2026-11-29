package br.edu.cesar.filafood.parte2.restaurante;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

final class FalhaSimulada {

    private final int falharAposN;
    private final AtomicInteger pedidosProcessados = new AtomicInteger();
    private final Path marcador = Path.of(
            System.getProperty("java.io.tmpdir"), "filafood-falha-restaurante");

    FalhaSimulada(int falharAposN) {
        if (falharAposN < 0) {
            throw new IllegalArgumentException("FALHAR_APOS_N deve ser maior ou igual a zero.");
        }
        this.falharAposN = falharAposN;
    }

    void aposCommit(String pedidoId) {
        if (falharAposN == 0 || pedidosProcessados.incrementAndGet() != falharAposN) {
            return;
        }

        try {
            Files.createFile(marcador);
        } catch (FileAlreadyExistsException erro) {
            return;
        } catch (IOException erro) {
            System.err.println("[restaurante] Não foi possível simular a falha: " + erro.getMessage());
            return;
        }

        System.out.printf("[restaurante] pedido=%s commit concluído; falha antes do ACK%n", pedidoId);
        System.out.flush();
        Runtime.getRuntime().halt(17);
    }
}