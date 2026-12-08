
package org.jax.mgi.fewi.objectGatherer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.SingularAttribute;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jax.mgi.fewi.objectGatherer.ObjectGathererInterface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class HibernateObjectGatherer<T> implements ObjectGathererInterface<T> {
    private final Logger logger = LoggerFactory.getLogger(HibernateObjectGatherer.class);
    @Autowired
    private SessionFactory sessionFactory;

    @Transactional(readOnly = true)
    public T get(Class<T> modelObj, String keyStr) {
        logger.debug("gathering object for keys - {}", keyStr);
        if (sessionFactory == null || modelObj == null) {
            logger.warn("null sessionFactory or model class");
            return null;
        }
        Integer key = Integer.parseInt(keyStr);
        return sessionFactory.getCurrentSession().find(modelObj, key);
    }

    @Transactional(readOnly = true)
    public List<T> getIndividually(Class<T> modelObj, List<String> keys) {
        logger.debug("gathering objects for keys - {}", keys);
        List<T> results = new ArrayList<>();
        for (String key : keys) {
            results.add(this.get(modelObj, key));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public List<T> get(Class<T> modelObj, List<String> keys) {
        return get(modelObj, keys, "primary key", "int");
    }

    @Transactional(readOnly = true)
    public List<T> get(Class<T> modelObj, String key, String fieldName) {
        List<String> keys = new ArrayList<>();
        keys.add(key);
        return get(modelObj, keys, fieldName, "String");
    }

    @Transactional(readOnly = true)
    public List<T> get(Class<T> modelObj, List<String> keys, String fieldName) {
        return get(modelObj, keys, fieldName, "String");
    }

    @Transactional(readOnly = true)
    public List<T> get(Class<T> modelObj, List<String> keys, String fieldName, String fieldType) {
        logger.debug("HibernateObjectGatherer.get(): {} object keys submitted", keys.size());
        List<T> orderedResults = new ArrayList<>();
        if (keys.isEmpty()) return orderedResults;

        Session s = sessionFactory.getCurrentSession();
        CriteriaBuilder cb = s.getCriteriaBuilder();
        List<Object> keyObjs = formatKeys(keys, fieldType);
        List<T> queryResults = new ArrayList<>();

        String queryField = fieldName.equals("primary key")
                ? getPrimaryKeyField(modelObj)
                : fieldName;

        int step = 10000;
        for (int begin = 0; begin < keyObjs.size(); begin += step) {
            int end = Math.min(begin + step, keyObjs.size());
            List<Object> inList = keyObjs.subList(begin, end);

            CriteriaQuery<T> cq = cb.createQuery(modelObj);
            Root<T> root = cq.from(modelObj);
            cq.select(root).where(root.get(queryField).in(inList));

            queryResults.addAll(s.createQuery(cq).getResultList());
        }

        logger.debug("HibernateObjectGatherer.get(): Got all from database");

        Map<String, T> resultsMap = new LinkedHashMap<>();
        for (T result : queryResults) {
            Object value = fieldName.equals("primary key")
                    ? s.getIdentifier(result)
                    : s.getEntityManagerFactory()
                        .getPersistenceUnitUtil()
                        .getIdentifier(result);

            if (!fieldName.equals("primary key")) {
                value = getPropertyValue(result, fieldName);
            }
            if (value != null) {
                resultsMap.put(value.toString(), result);
            }
        }

        for (String key : keys) {
            T result = resultsMap.get(key);
            if (result != null) orderedResults.add(result);
        }

        logger.debug("HibernateObjectGatherer.get(): Re-ordered results; Finished");
        return orderedResults;
    }

    private String getPrimaryKeyField(Class<T> modelObj) {
        EntityType<T> entityType = sessionFactory.getMetamodel().entity(modelObj);
        return entityType.getId(entityType.getIdType().getJavaType()).getName();
    }

    private Object getPropertyValue(T entity, String fieldName) {
        try {
            var descriptor = java.beans.Introspector
                .getBeanInfo(entity.getClass())
                .getPropertyDescriptors();
            for (var property : descriptor) {
                if (property.getName().equals(fieldName) && property.getReadMethod() != null) {
                    return property.getReadMethod().invoke(entity);
                }
            }
            throw new IllegalArgumentException("Unknown property: " + fieldName);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read property: " + fieldName, e);
        }
    }

    public List<Object> formatKeys(List<String> keys, String fieldType) {
        List<Object> keyObjs = new ArrayList<>();
        if ("int".equals(fieldType)) {
            try {
                for (String key : keys) keyObjs.add(Integer.parseInt(key));
                return keyObjs;
            } catch (NumberFormatException e) {
                keyObjs.clear();
            }
        }
        keyObjs.addAll(keys);
        return keyObjs;
    }
}
