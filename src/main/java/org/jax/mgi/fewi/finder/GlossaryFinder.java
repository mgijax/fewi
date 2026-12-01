package org.jax.mgi.fewi.finder;

import java.util.List;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jax.mgi.fe.datamodel.GlossaryTerm;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class GlossaryFinder {

    @Autowired
    private SessionFactory sessionFactory;

    /* returns all glossary terms for the index page */
    public List<GlossaryTerm> getGlossaryIndex() {
        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<GlossaryTerm> cq = cb.createQuery(GlossaryTerm.class);
        Root<GlossaryTerm> root = cq.from(GlossaryTerm.class);
        cq.select(root).orderBy(cb.asc(root.get("displayName")));
        return s.createQuery(cq).getResultList();
    }

    public GlossaryTerm getGlossaryTerm(String glossaryKey) {
        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<GlossaryTerm> cq = cb.createQuery(GlossaryTerm.class);
        Root<GlossaryTerm> root = cq.from(GlossaryTerm.class);
        cq.select(root).where(cb.equal(root.get("glossaryKey"), glossaryKey));
        return s.createQuery(cq).uniqueResult();
    }
}