
package org.jax.mgi.fewi.hunter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.hibernate.SessionFactory;
import org.hibernate.query.Query;
import org.jax.mgi.fe.datamodel.Accession;
import org.jax.mgi.fewi.searchUtil.SearchParams;
import org.jax.mgi.fewi.searchUtil.SearchResults;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class HibernateAccessionSummaryHunter<T> {
    private final Logger logger = LoggerFactory.getLogger(HibernateAccessionSummaryHunter.class);
    @Autowired
    private SessionFactory sessionFactory;
    private final Map<String, List<String>> typeMap = new HashMap<>();

    public HibernateAccessionSummaryHunter() {
        List<String> uniprotItems = new ArrayList<>();
        uniprotItems.add("SWISS-PROT");
        uniprotItems.add("TrEMBL");
        typeMap.put("UniProt", uniprotItems);
        List<String> nomenItems = new ArrayList<>();
        nomenItems.add("old symbol");
        nomenItems.add("%synonym");
        nomenItems.add("% symbol");
        nomenItems.add("current name");
        typeMap.put("nomen", nomenItems);
        List<String> genbankItems = new ArrayList<>();
        genbankItems.add("GenBank");
        genbankItems.add("RefSeq");
        typeMap.put("GenBank", genbankItems);
    }

    public void hunt(SearchParams searchParams, SearchResults<T> searchResults) {
        logger.debug("-> hunt");
        String accId = searchParams.getFilter().getValue();
        if (accId == null || accId.trim().isEmpty()) {
            logger.debug("return empty");
            return;
        }
        Query<Accession> query = sessionFactory.getCurrentSession().createQuery(
            "FROM Accession WHERE lower(searchId) = :searchID ORDER BY sequenceNum DESC",
            Accession.class
        );
        query.setParameter("searchID", accId.toLowerCase(Locale.ROOT));
        logger.debug("run query");
        int pageSize = searchParams.getPageSize();
        int startIndex = searchParams.getStartIndex();
        List<T> bm = new ArrayList<>();
        List<Accession> qr = query.getResultList();
        logger.debug("This is the size of the results: {}", qr.size());
        logger.debug("-> query complete");
        int start = 0;
        for (Accession item : qr) {
            if (start >= startIndex && start < (long) startIndex + pageSize) {
                @SuppressWarnings("unchecked")
                T result = (T) item;
                bm.add(result);
            }
            start++;
        }
        logger.debug("-> results parsed");
        searchResults.setTotalCount(qr.size());
        searchResults.setResultObjects(bm);
    }
}
