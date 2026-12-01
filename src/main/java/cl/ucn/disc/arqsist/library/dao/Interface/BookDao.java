/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao.Interface;

import cl.ucn.disc.arqsist.library.model.Book;

import java.util.List;

/**
 * The BookDao interface.
 */
public interface BookDao extends CrudDao<Book> {

    /**
     * Lists one page of books ordered by id ascending.
     *
     * @param offset the zero-based row offset
     * @param limit  the maximum number of rows
     * @return the books of the page
     */
    List<Book> listPage(long offset, int limit);

    /**
     * Counts the total number of books.
     *
     * @return the book count
     */
    long count();
}
