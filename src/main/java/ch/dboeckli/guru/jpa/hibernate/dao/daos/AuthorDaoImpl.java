package ch.dboeckli.guru.jpa.hibernate.dao.daos;

import ch.dboeckli.guru.jpa.hibernate.dao.domain.Author;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class AuthorDaoImpl implements AuthorDao {

    private static final String LAST_NAME = "last_name";

    private final EntityManagerFactory emf;

    @Override
    public Author getById(Long id) {
        try (EntityManager em = getEntityManager()) {
            return em.find(Author.class, id);
        }
    }

    @Override
    public Author findAuthorByName(String firstName, String lastName) {
        try (EntityManager em = getEntityManager()) {
            TypedQuery<Author> query = em.createQuery(
                    "SELECT author FROM Author author WHERE author.firstName = :first_name and author.lastName = :last_name",
                    Author.class);
            query.setParameter("first_name", firstName);
            query.setParameter(LAST_NAME, lastName);
            return query.getSingleResult();
        }
    }

    @Override
    public Author findAuthorByNameWithNamedQuery(String firstName, String lastName) {
        try (EntityManager em = getEntityManager()) {
            TypedQuery<Author> typedQuery = em.createNamedQuery(Author.FIND_BY_NAME_QUERY, Author.class);
            typedQuery.setParameter("first_name", firstName);
            typedQuery.setParameter(LAST_NAME, lastName);
            return typedQuery.getSingleResult();
        }
    }

    @Override
    public List<Author> listAuthorByLastNameLike(String lastName) {
        try (EntityManager em = getEntityManager()) {
            TypedQuery<Author> query = em
                .createQuery("SELECT author FROM Author author WHERE author.lastName LIKE :last_name", Author.class);
            query.setParameter(LAST_NAME, lastName + "%");
            return query.getResultList();
        }
    }

    @Override
    public List<Author> findAllAuthors() {
        try (EntityManager em = getEntityManager()) {
            TypedQuery<Author> typedQuery = em.createNamedQuery(Author.FIND_ALL_QUERY, Author.class);
            return typedQuery.getResultList();
        }
    }

    @Override
    public List<Author> findAllAuthorsByLastName(String lastname, Pageable pageable) {
        try (EntityManager em = getEntityManager()) {
            String hql = "SELECT a FROM Author a where a.lastName = :lastName ";

            if (pageable.getSort().getOrderFor("firstname") != null) {
                hql = hql + " order by a.firstName "
                        + Objects.requireNonNull(pageable.getSort().getOrderFor("firstname")).getDirection().name();
            }

            TypedQuery<Author> query = em.createQuery(hql, Author.class);

            query.setParameter("lastName", lastname);
            query.setFirstResult(Math.toIntExact(pageable.getOffset()));
            query.setMaxResults(pageable.getPageSize());

            return query.getResultList();
        }
    }

    @Override
    public Author saveNewAuthor(Author author) {
        try (EntityManager em = getEntityManager()) {
            em.getTransaction().begin();
            em.persist(author);
            em.flush();
            em.getTransaction().commit();
            return author;
        }
    }

    @Override
    public Author updateAuthor(Author author) {
        try (EntityManager em = getEntityManager()) {
            em.joinTransaction();
            Author mergedAuthor = em.merge(author);
            em.flush();
            em.clear();
            em.getTransaction().commit();
            return mergedAuthor;
        }
    }

    @Override
    public void deleteAuthorById(Long id) {
        try (EntityManager em = getEntityManager()) {
            em.getTransaction().begin();
            Author author = em.find(Author.class, id);
            em.remove(author);
            em.flush();
            em.getTransaction().commit();
        }
    }

    @Override
    public Author findAuthorByNameCriteria(String firstName, String lastName) {
        try (EntityManager em = getEntityManager()) {
            CriteriaBuilder criteriaBuilder = em.getCriteriaBuilder();
            CriteriaQuery<Author> criteriaQuery = criteriaBuilder.createQuery(Author.class);

            Root<Author> fromAuthor = criteriaQuery.from(Author.class);

            ParameterExpression<String> firstNameParam = criteriaBuilder.parameter(String.class);
            ParameterExpression<String> lastNameParam = criteriaBuilder.parameter(String.class);

            Predicate firstNamePred = criteriaBuilder.equal(fromAuthor.get("firstName"), firstNameParam);
            Predicate lastNamePred = criteriaBuilder.equal(fromAuthor.get("lastName"), lastNameParam);

            criteriaQuery.select(fromAuthor).where(criteriaBuilder.and(firstNamePred, lastNamePred));

            TypedQuery<Author> typedQuery = em.createQuery(criteriaQuery);
            typedQuery.setParameter(firstNameParam, firstName);
            typedQuery.setParameter(lastNameParam, lastName);

            return typedQuery.getSingleResult();
        }
    }

    @Override
    public Author findAuthorByNameNative(String firstName, String lastName) {
        try (EntityManager em = getEntityManager()) {
            Query nativeQuery = em
                .createNativeQuery("SELECT * FROM author a WHERE a.first_name = ? and a.last_name = ?", Author.class);

            nativeQuery.setParameter(1, firstName);
            nativeQuery.setParameter(2, lastName);

            return (Author) nativeQuery.getSingleResult();
        }
    }

    private EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

}
