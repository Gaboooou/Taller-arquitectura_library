/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */

package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.controller.BookController;
import cl.ucn.disc.arqsist.library.dao.Interface.BookDao;
import cl.ucn.disc.arqsist.library.dao.OrmliteBookDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.model.Book;
import cl.ucn.disc.arqsist.library.service.BookService;
import cl.ucn.disc.arqsist.library.service.Page;
import io.javalin.Javalin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Acceptance tests for book pagination (Error #20).
 */
final class BookPaginationTest {

    /**
     * The book service under test.
     */
    private BookService bookService;

    /**
     * Sets up an isolated in-memory database with 25 books before each test.
     *
     * @throws Exception if the database cannot be initialized
     */
    @BeforeEach
    void setUp() throws Exception {
        Database db = new Database("jdbc:sqlite::memory:");
        BookDao bookDao = new OrmliteBookDao(db.connectionSource());
        bookService = new BookService(bookDao);

        for (int i = 1; i <= 25; i++) {
            bookService.create(new Book(
                    "Book " + i,
                    "Author " + i,
                    String.format("%013d", i),
                    3
            ));
        }
    }

    /**
     * Verifies default page size (20), ascending id order, and total count (25).
     */
    @Test
    void firstPageHasExpectedSizeOrderAndTotal() {
        Page<Book> page = bookService.listPage(1, 20);

        assertEquals(1, page.page());
        assertEquals(20, page.size());
        assertEquals(25L, page.total());

        List<Book> items = page.items();
        assertEquals(20, items.size());
        assertEquals(1, items.get(0).getId());
        assertEquals(20, items.get(19).getId());

        for (int i = 0; i < items.size() - 1; i++) {
            assertTrue(items.get(i).getId() < items.get(i + 1).getId());
        }
    }

    /**
     * Verifies the partial last page (5 remaining books) and an empty page past the end.
     */
    @Test
    void lastPageAndBeyondReturnExpectedItemsAndTrueTotal() {
        Page<Book> lastPage = bookService.listPage(2, 20);
        assertEquals(5, lastPage.items().size());
        assertEquals(21, lastPage.items().get(0).getId());
        assertEquals(25, lastPage.items().get(4).getId());
        assertEquals(25L, lastPage.total());

        Page<Book> afterLast = bookService.listPage(3, 20);
        assertTrue(afterLast.items().isEmpty());
        assertEquals(25L, afterLast.total());
    }

    /**
     * Verifies the three invalid input cases (page < 1, size < 1, size > 100).
     */
    @Test
    void badInputsThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> bookService.listPage(0, 20));
        assertThrows(IllegalArgumentException.class, () -> bookService.listPage(1, 0));
        assertThrows(IllegalArgumentException.class, () -> bookService.listPage(1, 101));
    }

    /**
     * Verifies HTTP route defaults, envelope JSON, and HTTP 400 on bad query parameters.
     *
     * @throws Exception if an HTTP error occurs
     */
    @Test
    void httpGetBooksReturnsPageEnvelopeAndMapsBadInputsTo400() throws Exception {
        BookController controller = new BookController(bookService);
        Javalin app = Javalin.create(config -> {
            config.routes.exception(IllegalArgumentException.class, (e, ctx) ->
                    ctx.status(400).json(Map.of("error", e.getMessage())));
            controller.register(config);
        }).start(0);

        try {
            HttpClient client = HttpClient.newHttpClient();
            String baseUrl = "http://127.0.0.1:" + app.port();

            HttpResponse<String> okRes = client.send(
                    HttpRequest.newBuilder(URI.create(baseUrl + "/books")).GET().build(),
                    HttpResponse.BodyHandlers.ofString()
            );
            assertEquals(200, okRes.statusCode());
            assertTrue(okRes.body().contains("\"items\":"));
            assertTrue(okRes.body().contains("\"total\":25"));

            for (String badQuery : List.of("?page=0", "?size=0", "?size=101", "?page=abc")) {
                HttpResponse<String> badRes = client.send(
                        HttpRequest.newBuilder(URI.create(baseUrl + "/books" + badQuery)).GET().build(),
                        HttpResponse.BodyHandlers.ofString()
                );
                assertEquals(400, badRes.statusCode(), "Expected 400 for " + badQuery);
            }
        } finally {
            app.stop();
        }
    }
}
