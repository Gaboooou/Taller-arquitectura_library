/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.dao;

import cl.ucn.disc.arqsist.library.dao.Interface.BookDao;
import cl.ucn.disc.arqsist.library.model.Book;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.List;

/**
 * The OrmliteBookDao class.
 */
public final class OrmliteBookDao extends BaseDao<Book> implements BookDao {

    /**
     * Instantiates a new Ormlite book dao.
     *
     * @param connectionSource the connection source
     */
    public OrmliteBookDao(ConnectionSource connectionSource) {
        super(connectionSource, Book.class);
    }

    @Override
    public List<Book> listPage(long offset, int limit) {
        try {
            return dao.queryBuilder()
                    .orderBy("id", true)
                    .limit((long) limit)
                    .offset(offset)
                    .query();
        } catch (SQLException e) {
            throw new RuntimeException("Error listing books", e);
        }
    }

    @Override
    public long count() {
        try {
            return dao.countOf();
        } catch (SQLException e) {
            throw new RuntimeException("Error counting books", e);
        }
    }
}
