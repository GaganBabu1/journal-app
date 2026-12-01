package com.example.journalApp.repository;

import com.example.journalApp.entity.Reflection;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReflectionRepository extends MongoRepository<Reflection, ObjectId> {

    Page<Reflection> findByUserId(String userId, Pageable pageable);
}
