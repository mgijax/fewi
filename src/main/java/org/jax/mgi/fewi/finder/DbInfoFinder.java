package org.jax.mgi.fewi.finder;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jax.mgi.fe.datamodel.DatabaseInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;


/*-------*/
/* class */
/*-------*/

/*
 * This finder is responsible for finding (s)
 */

@Repository
public class DbInfoFinder {

    /*--------------------*/
    /* instance variables */
    /*--------------------*/
    private final Logger logger = LoggerFactory.getLogger(DbInfoFinder.class);
    
    // cache the database date once retrieved, as it doesn't change during the life of the webapp
    private Date dbDate = null;

    @Autowired
    private SessionFactory sessionFactory;

    /*
     * Get the MGD source database date
     */
    public Date getSourceDatabaseDate() {
        if (dbDate != null) return dbDate;
        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<DatabaseInfo> cq = cb.createQuery(DatabaseInfo.class);
        Root<DatabaseInfo> root = cq.from(DatabaseInfo.class);
        cq.select(root).where(cb.equal(root.get("name"), "built from mgd database date"));
        List<DatabaseInfo> infos = s.createQuery(cq).setMaxResults(1).getResultList();
        if (!infos.isEmpty()) {
            DatabaseInfo info = infos.get(0);
            DateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            try {
                dbDate = df.parse(info.getValue());
                return dbDate;
            } catch (ParseException e) {
                logger.error("Could not convert database date", e);
            }
        }
        return null;
    }

}
