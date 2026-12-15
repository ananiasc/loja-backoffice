package br.com.ananias.lojabackoffice.specifications;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

public class SpecificationBuilder<T> {

    private static final char ESCAPE = '\\';

    private final Root<T> root;
    private final CriteriaBuilder cb;
    private final List<Predicate> predicates = new ArrayList<>();
    private Join<?, ?> currentJoin;

    private SpecificationBuilder(Root<T> root, CriteriaBuilder cb) {
        this.root = Objects.requireNonNull(root);
        this.cb = Objects.requireNonNull(cb);
    }

    public static <T> SpecificationBuilder<T> create(Root<T> root, CriteriaBuilder cb) {
        return new SpecificationBuilder<>(root, cb);
    }

    public SpecificationBuilder<T> whereEqual(String field, Object value) {
        if (value != null) {
            predicates.add(cb.equal(resolvePath(field), value));
        }
        return this;
    }

    public SpecificationBuilder<T> whereNotEqual(String field, Object value) {
        if (value != null) {
            predicates.add(cb.notEqual(resolvePath(field), value));
        }
        return this;
    }

    public SpecificationBuilder<T> whereLike(String field, String value) {
        return whereLike(field, value, MatchMode.ANYWHERE);
    }

    public SpecificationBuilder<T> whereLike(String field, String value, MatchMode mode) {
        if (preenchido(value)) {
            predicates.add(cb.like(resolvePath(field), mode.toPattern(value.strip()), ESCAPE));
        }
        return this;
    }

    public SpecificationBuilder<T> whereIlike(String field, String value) {
        return whereIlike(field, value, MatchMode.ANYWHERE);
    }

    public SpecificationBuilder<T> whereIlike(String field, String value, MatchMode mode) {
        if (preenchido(value)) {
            String padrao = mode.toPattern(value.strip().toLowerCase(Locale.ROOT));
            predicates.add(cb.like(cb.lower(resolvePath(field)), padrao, ESCAPE));
        }
        return this;
    }

    public SpecificationBuilder<T> whereIn(String field, Collection<?> values) {
        if (values != null && !values.isEmpty()) {
            predicates.add(resolvePath(field).in(values));
        }
        return this;
    }

    public SpecificationBuilder<T> whereNotIn(String field, Collection<?> values) {
        if (values != null && !values.isEmpty()) {
            predicates.add(cb.not(resolvePath(field).in(values)));
        }
        return this;
    }

    public <Y extends Comparable<? super Y>> SpecificationBuilder<T> whereBetween(String field, Y start, Y end) {
        Path<Y> path = resolvePath(field);
        if (start != null) {
            predicates.add(cb.greaterThanOrEqualTo(path, start));
        }
        if (end != null) {
            predicates.add(cb.lessThanOrEqualTo(path, end));
        }
        return this;
    }

    public <Y extends Comparable<? super Y>> SpecificationBuilder<T> whereGreaterThan(String field, Y value) {
        if (value != null) {
            predicates.add(cb.greaterThan(resolvePath(field), value));
        }
        return this;
    }

    public SpecificationBuilder<T> whereTrue(Expression<Boolean> expression) {
        if (expression != null) {
            predicates.add(cb.isTrue(expression));
        }
        return this;
    }

    public SpecificationBuilder<T> whereFalse(Expression<Boolean> expression) {
        if (expression != null) {
            predicates.add(cb.isFalse(expression));
        }
        return this;
    }

    public SpecificationBuilder<T> whereNull(String field) {
        predicates.add(cb.isNull(resolvePath(field)));
        return this;
    }

    public SpecificationBuilder<T> whereNotNull(String field) {
        predicates.add(cb.isNotNull(resolvePath(field)));
        return this;
    }

    public <Y> SpecificationBuilder<T> join(String associationPath,
                                            Function<Join<T, Y>, SpecificationBuilder<T>> joinFunction) {
        return aplicarNoJoin(root.join(associationPath), joinFunction);
    }

    public <Y> SpecificationBuilder<T> leftJoin(String associationPath,
                                                Function<Join<T, Y>, SpecificationBuilder<T>> joinFunction) {
        return aplicarNoJoin(root.join(associationPath, JoinType.LEFT), joinFunction);
    }

    public Predicate build() {
        if (predicates.isEmpty()) {
            return cb.conjunction();
        }
        return cb.and(predicates.toArray(new Predicate[0]));
    }

    public Predicate buildOr() {
        if (predicates.isEmpty()) {
            return cb.disjunction();
        }
        return cb.or(predicates.toArray(new Predicate[0]));
    }

    private <Y> SpecificationBuilder<T> aplicarNoJoin(Join<T, Y> join,
                                                      Function<Join<T, Y>, SpecificationBuilder<T>> joinFunction) {
        currentJoin = join;
        try {
            return joinFunction.apply(join);
        } finally {
            currentJoin = null;
        }
    }

    private static boolean preenchido(String value) {
        return value != null && !value.isBlank();
    }

    @SuppressWarnings("unchecked")
    private <Y> Path<Y> resolvePath(String fieldPath) {
        Path<?> path = root;
        if (currentJoin != null) {
            path = currentJoin;
        }
        for (String part : fieldPath.split("\\.")) {
            path = path.get(part);
        }
        return (Path<Y>) path;
    }
}
