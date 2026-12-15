package br.com.ananias.lojabackoffice.browser;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Playwright;

public final class NavegadorChromium {

    private static Playwright playwright;
    private static Browser navegador;

    private NavegadorChromium() {
    }

    public static synchronized Browser abrir() {
        if (navegador == null) {
            playwright = Playwright.create();
            navegador = playwright.chromium().launch();
            Runtime.getRuntime().addShutdownHook(new Thread(NavegadorChromium::fechar));
        }
        return navegador;
    }

    private static void fechar() {
        navegador.close();
        playwright.close();
    }
}
