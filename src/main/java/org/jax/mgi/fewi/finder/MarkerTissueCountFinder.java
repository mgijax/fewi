package org.jax.mgi.fewi.finder;

import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jax.mgi.fe.datamodel.MarkerTissueCount;
import org.jax.mgi.fewi.searchUtil.Paginator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class MarkerTissueCountFinder {

    @Autowired
    private SessionFactory sessionFactory;

    public List<MarkerTissueCount> getTissues(String mrkKey) {
        return getTissues(mrkKey, null);
    }

    public List<MarkerTissueCount> getTissues(String mrkKey, Paginator page) {
        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<MarkerTissueCount> cq = cb.createQuery(MarkerTissueCount.class);
        Root<MarkerTissueCount> root = cq.from(MarkerTissueCount.class);

        cq.select(root)
          .where(cb.equal(root.get("markerKey"), Integer.parseInt(mrkKey)))
          .orderBy(cb.asc(root.get("sequenceNum")));

        var query = s.createQuery(cq);

        if (page != null) {
            query.setFirstResult(page.getStartIndex());
            query.setMaxResults(page.getResults());
        }

        return query.getResultList();
    }

    public Integer getTissueTotalCount(String mrkKey) {
        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<MarkerTissueCount> root = cq.from(MarkerTissueCount.class);

        cq.select(cb.count(root))
          .where(cb.equal(root.get("markerKey"), Integer.parseInt(mrkKey)));

        return Math.toIntExact(s.createQuery(cq).getSingleResult());
    }
}