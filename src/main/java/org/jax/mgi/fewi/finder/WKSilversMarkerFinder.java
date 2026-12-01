package org.jax.mgi.fewi.finder;

import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jax.mgi.fe.datamodel.WKSilversMarker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class WKSilversMarkerFinder {
    private final Logger logger = LoggerFactory.getLogger(WKSilversMarkerFinder.class);

    @Autowired
    private SessionFactory sessionFactory;

    public List<WKSilversMarker> getWKSilversMarkers() {
        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<WKSilversMarker> cq = cb.createQuery(WKSilversMarker.class);
        Root<WKSilversMarker> root = cq.from(WKSilversMarker.class);
        cq.select(root)
          .where(cb.ge(root.get("uniqueKey"), 0))
          .orderBy(cb.asc(root.get("sequenceNum")));

        logger.info("Query: {}", cq);

        List<WKSilversMarker> markers = s.createQuery(cq).getResultList();
        logger.info("Found {} markers", markers.size());
        return markers;
    }
}