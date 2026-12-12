package com.hejingbo.library.repository;

import com.hejingbo.library.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, String>, JpaSpecificationExecutor<Book> {

    @Query("select distinct b.type from Book b where b.type is not null and b.type <> '' order by b.type")
    List<String> findDistinctTypes();

    long countByStatus(String status);
}
