
package org.jax.mgi.fewi.hunter;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jax.mgi.fe.datamodel.AlleleSystem;
import org.jax.mgi.fewi.searchUtil.Filter;
import org.jax.mgi.fewi.searchUtil.SearchConstants;
import org.jax.mgi.fewi.searchUtil.SearchParams;
import org.jax.mgi.fewi.searchUtil.SearchResults;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class HibernateAlleleSystemHunter {
    private final Logger logger = LoggerFactory.getLogger(HibernateAlleleSystemHunter.class);

    @Autowired
    private SessionFactory sessionFactory;

    public void hunt(SearchParams searchParams, SearchResults<AlleleSystem> searchResults) {
        logger.debug("-> HibernateAlleleSystemHunter.hunt()");
        List<Filter> fList = searchParams.getFilter().getNestedFilters();
        if (fList == null) {
            logger.debug("no filters; return empty");
            return;
        }

        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<AlleleSystem> cq = cb.createQuery(AlleleSystem.class);
        Root<AlleleSystem> root = cq.from(AlleleSystem.class);
        List<Predicate> predicates = new ArrayList<>();

        for (Filter f : fList) {
            String prop = f.getProperty();
            if (SearchConstants.ALL_ID.equals(prop)) {
                predicates.add(cb.equal(root.get("alleleID"), f.getValue()));
                logger.debug("adding alleleId={}", f.getValue());
            } else if (SearchConstants.CRE_SYSTEM_KEY.equals(prop)) {
                predicates.add(cb.equal(root.get("systemKey"), f.getValue()));
                logger.debug("adding systemKey={}", f.getValue());
            } else if (SearchConstants.CRE_SYSTEM.equals(prop)) {
                predicates.add(cb.equal(root.get("system"), f.getValue()));
                logger.debug("adding system={}", f.getValue());
            } else {
                logger.debug("unknown filter ({}); return empty", prop);
                return;
            }
        }

        cq.select(root).where(predicates.toArray(new Predicate[0]));
        logger.debug("run query: {}", cq);

        List<AlleleSystem> qr = s.createQuery(cq)
            .setMaxResults(searchParams.getPageSize())
            .setFirstResult(searchParams.getStartIndex())
            .getResultList();

        logger.debug("This is the size of the results: {}", qr.size());
        logger.debug("-> query complete");
        logger.debug("-> results parsed");

        searchResults.setTotalCount(qr.size());
        searchResults.setResultObjects(qr);
    }
}
