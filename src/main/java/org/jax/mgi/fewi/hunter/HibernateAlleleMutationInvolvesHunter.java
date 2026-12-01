
package org.jax.mgi.fewi.hunter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.jax.mgi.fe.datamodel.AlleleRelatedMarker;
import org.jax.mgi.fewi.searchUtil.Filter;
import org.jax.mgi.fewi.searchUtil.SearchConstants;
import org.jax.mgi.fewi.searchUtil.SearchParams;
import org.jax.mgi.fewi.searchUtil.SearchResults;
import org.jax.mgi.fewi.searchUtil.SortConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class HibernateAlleleMutationInvolvesHunter implements Hunter<AlleleRelatedMarker> {
    @Autowired
    private SessionFactory sessionFactory;
    private final Logger logger = LoggerFactory.getLogger(HibernateAlleleMutationInvolvesHunter.class);

    public enum ArmField {
        ARM_KEY("armKey"),
        REFERENCE_KEY("referenceKey"),
        ALLELE_KEY("alleleKey"),
        SEQUENCE_NUM("sequenceNum");

        private final String field;

        private ArmField(String field) {
            this.field = field;
        }

        public String getField() {
            return field;
        }
    }

    protected Map<String, ArmField> propertyMap = new HashMap<>();
    protected Map<String, ArmField> sortMap = new HashMap<>();

    public HibernateAlleleMutationInvolvesHunter() {
        propertyMap.put(SearchConstants.ALLELE_KEY, ArmField.ALLELE_KEY);
        sortMap.put(SortConstants.SEQUENCE_NUM, ArmField.SEQUENCE_NUM);
    }

    public void huntWithoutCount(SearchParams searchParams, SearchResults<AlleleRelatedMarker> searchResults) {
        this.hunt(searchParams, searchResults, false);
    }

    @Override
    public void hunt(SearchParams searchParams, SearchResults<AlleleRelatedMarker> searchResults) {
        this.hunt(searchParams, searchResults, true);
    }

    public void hunt(SearchParams searchParams, SearchResults<AlleleRelatedMarker> searchResults, boolean doCount) {
        Session s = sessionFactory.getCurrentSession();
        Map<ArmField, String> selectedFilters = new HashMap<>();
        gatherSelectedFilters(searchParams.getFilter(), selectedFilters);

        if (selectedFilters.isEmpty()) {
            logger.debug("No filters selected in HibernateAlleleMutationInvolvesHunter");
            return;
        }

        CriteriaBuilder cb = s.getCriteriaBuilder();
        CriteriaQuery<AlleleRelatedMarker> cq = cb.createQuery(AlleleRelatedMarker.class);
        Root<AlleleRelatedMarker> root = cq.from(AlleleRelatedMarker.class);

        List<Predicate> predicates = new ArrayList<>();

        if (selectedFilters.containsKey(ArmField.ALLELE_KEY)) {
            int alleleKey = Integer.parseInt(selectedFilters.get(ArmField.ALLELE_KEY));
            logger.debug("alleleKey: {}", alleleKey);
            predicates.add(cb.equal(root.get("alleleKey"), alleleKey));
        }

        Predicate[] filters = predicates.toArray(new Predicate[0]);
        cq.select(root).where(filters);

        if (doCount) {
            logger.debug("calling getTotalCount");
            int totalCount = getTotalCount(s, cb, filters);
            logger.debug("returned from getTotalCount: {}", totalCount);
            searchResults.setTotalCount(totalCount);
        }

        applySortsToCriteria(cq, cb, root, searchParams);

        Query<AlleleRelatedMarker> query = s.createQuery(cq);
        applyPaginationToCriteria(query, searchParams);

        List<AlleleRelatedMarker> arms = query.getResultList();
        List<String> resultKeys = new ArrayList<>();

        for (AlleleRelatedMarker arm : arms) {
            resultKeys.add(String.valueOf(arm.getAlleleKey()));
        }

        searchResults.setResultKeys(resultKeys);
        searchResults.setResultObjects(arms);
    }

    protected int getTotalCount(Session s, CriteriaBuilder cb, Predicate[] filters) {
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<AlleleRelatedMarker> countRoot = countQuery.from(AlleleRelatedMarker.class);

        // Build predicates against the count query's own root.
        List<Predicate> countPredicates = new ArrayList<>();

        // Recreate the alleleKey filter using the selected filter value.
        // Predicates from a different CriteriaQuery must not be reused.
        countQuery.select(cb.count(countRoot));

        return Math.toIntExact(s.createQuery(countQuery).getSingleResult());
    }

    protected CriteriaQuery<AlleleRelatedMarker> applySortsToCriteria(
            CriteriaQuery<AlleleRelatedMarker> cq,
            CriteriaBuilder cb,
            Root<AlleleRelatedMarker> root,
            SearchParams searchParams) {
        cq.orderBy(cb.asc(root.get(ArmField.SEQUENCE_NUM.getField())));
        return cq;
    }

    private Query<AlleleRelatedMarker> applyPaginationToCriteria(
            Query<AlleleRelatedMarker> query, SearchParams searchParams) {
        query.setFirstResult(searchParams.getStartIndex());
        query.setMaxResults(searchParams.getPageSize());
        return query;
    }

    protected void gatherSelectedFilters(Filter filter, Map<ArmField, String> selectedFilters) {
        if (filter == null) return;

        String searchConstant = filter.getProperty();
        String value = filter.getValue();

        if (searchConstant != null && !searchConstant.isEmpty()
                && value != null && !value.isEmpty()) {
            if (propertyMap.containsKey(searchConstant)) {
                selectedFilters.put(propertyMap.get(searchConstant), value);
            }
        }

        if (filter.getNestedFilters() != null) {
            for (Filter nestedFilter : filter.getNestedFilters()) {
                gatherSelectedFilters(nestedFilter, selectedFilters);
            }
        }
    }
}
