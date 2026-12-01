package org.jax.mgi.fewi.hunter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.jax.mgi.fe.datamodel.Sequence;
import org.jax.mgi.fewi.searchUtil.Filter;
import org.jax.mgi.fewi.searchUtil.SearchConstants;
import org.jax.mgi.fewi.searchUtil.SearchParams;
import org.jax.mgi.fewi.searchUtil.SearchResults;
import org.jax.mgi.fewi.searchUtil.Sort;
import org.jax.mgi.fewi.searchUtil.SortConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class HibernateSequenceHunter implements Hunter<Sequence> {
    @Autowired
    private SessionFactory sessionFactory;
    public enum SeqField {
        SEQ_ID("sequenceId"), REF_KEY("referenceKey"), MRK_KEY("markerKey"),
        SEQ_KEY("sequenceKey"), PROVIDER("provider"), SEQ_TYPE("sequenceType"),
        LENGTH("length"), BY_SEQ_TYPE("sequenceNum.bySequenceType"),
        BY_PROVIDER("sequenceNum.byProvider");
        private final String field;
        SeqField(String field) { this.field = field; }
        public String getField() { return field; }
    }
    protected Map<String, SeqField> propertyMap = new HashMap<>();
    protected Map<String, SeqField> sortMap = new HashMap<>();
    public HibernateSequenceHunter() {
        propertyMap.put(SearchConstants.SEQ_ID, SeqField.SEQ_ID);
        propertyMap.put(SearchConstants.MRK_KEY, SeqField.MRK_KEY);
        propertyMap.put(SearchConstants.REF_KEY, SeqField.REF_KEY);
        propertyMap.put(SearchConstants.SEQ_KEY, SeqField.SEQ_KEY);
        propertyMap.put(SearchConstants.SEQ_PROVIDER, SeqField.PROVIDER);
        sortMap.put(SortConstants.SEQUENCE_TYPE, SeqField.BY_SEQ_TYPE);
        sortMap.put(SortConstants.SEQUENCE_PROVIDER, SeqField.BY_PROVIDER);
        sortMap.put(SortConstants.SEQUENCE_LENGTH, SeqField.LENGTH);
    }
    public void huntWithoutCount(SearchParams params, SearchResults<Sequence> results) {
        hunt(params, results, false);
    }
    @Override
    public void hunt(SearchParams params, SearchResults<Sequence> results) {
        hunt(params, results, true);
    }
    public void hunt(SearchParams params, SearchResults<Sequence> results, boolean doCount) {
        Map<SeqField, String> filters = new HashMap<>();
        gatherSelectedFilters(params.getFilter(), filters);
        if (filters.isEmpty()) return;
        Session session = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = session.getCriteriaBuilder();
        if (doCount) results.setTotalCount(getTotalCount(session, cb, filters));
        CriteriaQuery<Sequence> cq = cb.createQuery(Sequence.class);
        Root<Sequence> root = cq.from(Sequence.class);
        cq.select(root).distinct(true).where(buildPredicates(cb, root, filters));
        applySortsToCriteria(cq, cb, root, params);
        Query<Sequence> query = session.createQuery(cq);
        applyPaginationToCriteria(query, params);
        List<Sequence> sequences = query.getResultList();
        List<String> keys = new ArrayList<>();
        for (Sequence sequence : sequences) keys.add(String.valueOf(sequence.getSequenceKey()));
        results.setResultKeys(keys);
        results.setResultObjects(sequences);
    }
    protected int getTotalCount(Session session, CriteriaBuilder cb, Map<SeqField, String> filters) {
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<Sequence> root = cq.from(Sequence.class);
        cq.select(cb.countDistinct(root)).where(buildPredicates(cb, root, filters));
        return Math.toIntExact(session.createQuery(cq).getSingleResult());
    }
    private Predicate[] buildPredicates(CriteriaBuilder cb, Root<Sequence> root, Map<SeqField, String> filters) {
        List<Predicate> predicates = new ArrayList<>();
        if (filters.containsKey(SeqField.SEQ_KEY))
            predicates.add(cb.equal(root.get("sequenceKey"), Integer.parseInt(filters.get(SeqField.SEQ_KEY))));
        if (filters.containsKey(SeqField.PROVIDER)) {
            String provider = filters.get(SeqField.PROVIDER);
            predicates.add("uniprot".equalsIgnoreCase(provider)
                ? root.get("provider").in(Arrays.asList("TrEMBL", "SWISS-PROT", "UniProt"))
                : cb.equal(root.get("provider"), provider));
        }
        if (filters.containsKey(SeqField.MRK_KEY))
            addMarkerKeyCriteria(cb, root, predicates, filters.get(SeqField.MRK_KEY));
        if (filters.containsKey(SeqField.REF_KEY))
            addReferenceKeyCriteria(cb, root, predicates, filters.get(SeqField.REF_KEY));
        if (filters.containsKey(SeqField.SEQ_ID))
            addSequenceIdCriteria(cb, root, predicates, filters.get(SeqField.SEQ_ID));
        return predicates.toArray(new Predicate[0]);
    }
    protected void addMarkerKeyCriteria(CriteriaBuilder cb, Root<Sequence> root, List<Predicate> predicates, String markerKey) {
        Join<?, ?> association = root.join("markerAssociations", JoinType.INNER);
        predicates.add(cb.equal(association.get("markerKey"), Integer.parseInt(markerKey)));
    }
    protected void addReferenceKeyCriteria(CriteriaBuilder cb, Root<Sequence> root, List<Predicate> predicates, String referenceKey) {
        Join<?, ?> association = root.join("referenceAssociations", JoinType.INNER);
        predicates.add(cb.equal(association.get("referenceKey"), Integer.parseInt(referenceKey)));
    }
    protected void addSequenceIdCriteria(CriteriaBuilder cb, Root<Sequence> root, List<Predicate> predicates, String sequenceId) {
        Join<?, ?> id = root.join("ids", JoinType.INNER);
        predicates.add(cb.equal(id.get("accID"), sequenceId));
    }
    protected CriteriaQuery<Sequence> applySortsToCriteria(CriteriaQuery<Sequence> cq, CriteriaBuilder cb,
            Root<Sequence> root, SearchParams params) {
        List<Sort> sorts = params.getSorts();
        if (sorts == null) return cq;
        List<Order> orders = new ArrayList<>();
        for (Sort sort : sorts) {
            SeqField field = sortMap.get(sort.getSort());
            if (field == null) continue;
            Path<?> path = root;
            for (String part : field.getField().split("\\.")) path = path.get(part);
            if (field == SeqField.LENGTH) {
                // Original behavior: NULL first ascending, NULL last descending.
                orders.add(sort.isDesc() ? cb.asc(cb.selectCase().when(cb.isNull(path), 1).otherwise(0))
                                         : cb.asc(cb.selectCase().when(cb.isNull(path), 0).otherwise(1)));
            }
            orders.add(sort.isDesc() ? cb.desc(path) : cb.asc(path));
        }
        if (!orders.isEmpty()) cq.orderBy(orders);
        return cq;
    }
    private Query<Sequence> applyPaginationToCriteria(Query<Sequence> query, SearchParams params) {
        query.setFirstResult(params.getStartIndex());
        query.setMaxResults(params.getPageSize());
        return query;
    }
    protected void gatherSelectedFilters(Filter filter, Map<SeqField, String> selectedFilters) {
        if (filter == null) return;
        String property = filter.getProperty();
        String value = filter.getValue();
        if (property != null && !property.isEmpty() && value != null && !value.isEmpty()) {
            SeqField field = propertyMap.get(property);
            if (field != null) selectedFilters.put(field, value);
        }
        if (filter.getNestedFilters() != null)
            for (Filter nested : filter.getNestedFilters()) gatherSelectedFilters(nested, selectedFilters);
    }
}
