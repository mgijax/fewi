
package org.jax.mgi.fewi.hunter;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.NativeQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

/**
 * A class that allows you to do SQL queries in the fe db,
 * because sometimes you just need to.
 */
@Repository
public class HibernateSqlHunter {
    private final Logger logger = LoggerFactory.getLogger(HibernateSqlHunter.class);

    @Autowired
    private SessionFactory sessionFactory;

    public List<List<String>> sql(String query) {
        logger.info("Doing SQL query: {}", query);
        Session session = sessionFactory.getCurrentSession();
        NativeQuery<?> squery = session.createNativeQuery(query);
        List<List<String>> retVal = new ArrayList<>();
        List<?> rows = squery.getResultList();
        for (Object result : rows) {
            Object[] row = result instanceof Object[] ? (Object[]) result : new Object[]{result};
            List<String> r = new ArrayList<>();
            for (Object value : row) {
                r.add(value == null ? null : value.toString());
            }
            retVal.add(r);
        }
        logger.info("Query returned {} rows.", retVal.size());
        return retVal;
    }
}
