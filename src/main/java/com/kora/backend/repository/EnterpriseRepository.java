package com.kora.backend.repository;

import com.kora.backend.entity.Enterprise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EnterpriseRepository extends JpaRepository<Enterprise, String> {

	@Query("select distinct e from Enterprise e left join e.users u "
			+ "where e.owner.id = :userId or u.id = :userId order by e.name asc")
	List<Enterprise> findAllOwnedByOrMemberOf(@Param("userId") String userId);

	@Query("select distinct e from Enterprise e left join e.users u "
			+ "where e.id = :id and (e.owner.id = :userId or u.id = :userId)")
	Optional<Enterprise> findByIdOwnedByOrMemberOf(
			@Param("id") String id,
			@Param("userId") String userId);

}
