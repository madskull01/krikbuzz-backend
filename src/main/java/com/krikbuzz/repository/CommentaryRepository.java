package com.krikbuzz.repository;

import com.krikbuzz.entity.Commentary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaryRepository extends JpaRepository<Commentary, String> {
}
