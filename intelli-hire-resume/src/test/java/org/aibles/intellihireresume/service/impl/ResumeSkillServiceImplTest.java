package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.aibles.intellihireresume.dto.request.ResumeSkillRequest;
import org.aibles.intellihireresume.dto.response.ResumeSkillResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.aibles.intellihireresume.entity.Skill;
import org.aibles.intellihireresume.entity.enums.SkillType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeSkillMapper;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.aibles.intellihireresume.repository.SkillRepository;
import org.aibles.intellihireresume.service.catalog.SkillCatalogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResumeSkillServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";
    private static final String RSK = "rs1";
    private static final String JAVA = "skill-java";
    private static final String DOCKER = "skill-docker";

    @Mock ResumeRepository resumeRepository;
    @Mock SkillRepository skillRepository;
    @Mock ResumeSkillRepository resumeSkillRepository;
    @Mock ResumeSkillMapper resumeSkillMapper;
    ResumeSkillServiceImpl resumeSkillService;

    /** Real SkillCatalogService over the mocked repository, so find-or-create is tested too. */
    @BeforeEach
    void setUp() {
        resumeSkillService = new ResumeSkillServiceImpl(resumeRepository, skillRepository,
                resumeSkillRepository, resumeSkillMapper, new SkillCatalogService(skillRepository));
    }

    private void resumeIsOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.of(Resume.builder().build()));
    }

    private Skill skill(String id) {
        Skill s = Skill.builder().name(id).build();
        s.setId(id);
        return s;
    }

    private ResumeSkillRequest request(String skillId) {
        ResumeSkillRequest r = new ResumeSkillRequest();
        r.setSkillId(skillId);
        return r;
    }

    @Test
    void list_resumeOfAnotherUser_throwsRes001() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeSkillService.list(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verify(resumeSkillRepository, never()).findByResumeIdOrderByPrimaryDescCreatedAtAsc(any());
    }

    @Test
    void create_unknownOrInactiveSkill_throwsSkl001() {
        resumeIsOwned();
        when(skillRepository.findByIdAndActiveTrue(JAVA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeSkillService.create(USER, RESUME, request(JAVA)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SKL_001);
        verify(resumeSkillRepository, never()).save(any());
    }

    @Test
    void create_skillAlreadyInResume_throwsSkl002() {
        resumeIsOwned();
        when(skillRepository.findByIdAndActiveTrue(JAVA)).thenReturn(Optional.of(skill(JAVA)));
        when(resumeSkillRepository.existsByResumeIdAndSkillId(RESUME, JAVA)).thenReturn(true);

        assertThatThrownBy(() -> resumeSkillService.create(USER, RESUME, request(JAVA)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SKL_002);
        verify(resumeSkillRepository, never()).save(any());
    }

    @Test
    void create_valid_savesWithResumeIdAndSkill() {
        // 1. CHUẨN BỊ
        resumeIsOwned();
        when(skillRepository.findByIdAndActiveTrue(JAVA)).thenReturn(Optional.of(skill(JAVA)));
        when(resumeSkillRepository.existsByResumeIdAndSkillId(RESUME, JAVA)).thenReturn(false);
        when(resumeSkillRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resumeSkillMapper.toResponse(any())).thenReturn(ResumeSkillResponse.builder().build());

        // 2. CHẠY
        resumeSkillService.create(USER, RESUME, request(JAVA));

        // 3. KIỂM TRA: lưu đúng resumeId trên URL và đúng skill trong danh mục
        ArgumentCaptor<ResumeSkill> captor = ArgumentCaptor.forClass(ResumeSkill.class);
        verify(resumeSkillRepository).save(captor.capture());
        assertThat(captor.getValue().getResumeId()).isEqualTo(RESUME);
        assertThat(captor.getValue().getSkill().getId()).isEqualTo(JAVA);
    }

    @Test
    void create_noSkillIdNorName_throwsSkl003() {
        resumeIsOwned();

        assertThatThrownBy(() -> resumeSkillService.create(USER, RESUME, new ResumeSkillRequest()))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SKL_003);
        verify(resumeSkillRepository, never()).save(any());
    }

    @Test
    void create_nameNotInCatalogue_addsSkillToCatalogue() {
        // Ứng viên dev game gõ "Unity" khi danh mục chưa có: hệ thống tự thêm, không cần migration
        resumeIsOwned();
        when(skillRepository.findByNameIgnoreCase("Unity")).thenReturn(Optional.empty());
        when(skillRepository.save(any())).thenAnswer(inv -> {
            Skill s = inv.getArgument(0);
            s.setId("skill-unity");
            return s;
        });
        when(resumeSkillRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resumeSkillMapper.toResponse(any())).thenReturn(ResumeSkillResponse.builder().build());
        ResumeSkillRequest req = new ResumeSkillRequest();
        req.setSkillName("  Unity ");

        resumeSkillService.create(USER, RESUME, req);

        ArgumentCaptor<Skill> created = ArgumentCaptor.forClass(Skill.class);
        verify(skillRepository).save(created.capture());
        assertThat(created.getValue().getName()).isEqualTo("Unity");
        assertThat(created.getValue().getType()).isEqualTo(SkillType.TECHNICAL);
    }

    @Test
    void create_nameDiffersOnlyInCase_reusesExistingSkill() {
        resumeIsOwned();
        Skill java = skill(JAVA);
        java.setActive(true);
        when(skillRepository.findByNameIgnoreCase("java")).thenReturn(Optional.of(java));
        when(resumeSkillRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resumeSkillMapper.toResponse(any())).thenReturn(ResumeSkillResponse.builder().build());
        ResumeSkillRequest req = new ResumeSkillRequest();
        req.setSkillName("java");

        resumeSkillService.create(USER, RESUME, req);

        verify(skillRepository, never()).save(any());
        ArgumentCaptor<ResumeSkill> captor = ArgumentCaptor.forClass(ResumeSkill.class);
        verify(resumeSkillRepository).save(captor.capture());
        assertThat(captor.getValue().getSkill().getId()).isEqualTo(JAVA);
    }

    @Test
    void update_switchToSkillAlreadyInResume_throwsSkl002() {
        resumeIsOwned();
        ResumeSkill existing = ResumeSkill.builder().resumeId(RESUME).skill(skill(JAVA)).build();
        when(resumeSkillRepository.findByIdAndResumeId(RSK, RESUME)).thenReturn(Optional.of(existing));
        when(skillRepository.findByIdAndActiveTrue(DOCKER)).thenReturn(Optional.of(skill(DOCKER)));
        when(resumeSkillRepository.existsByResumeIdAndSkillId(RESUME, DOCKER)).thenReturn(true);

        assertThatThrownBy(() -> resumeSkillService.update(USER, RESUME, RSK, request(DOCKER)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.SKL_002);
        verify(resumeSkillRepository, never()).save(any());
    }

    @Test
    void update_sameSkill_skipsDuplicateCheck() {
        resumeIsOwned();
        ResumeSkill existing = ResumeSkill.builder().resumeId(RESUME).skill(skill(JAVA)).build();
        when(resumeSkillRepository.findByIdAndResumeId(RSK, RESUME)).thenReturn(Optional.of(existing));
        when(skillRepository.findByIdAndActiveTrue(JAVA)).thenReturn(Optional.of(existing.getSkill()));
        when(resumeSkillRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resumeSkillMapper.toResponse(any())).thenReturn(ResumeSkillResponse.builder().build());

        resumeSkillService.update(USER, RESUME, RSK, request(JAVA));

        verify(resumeSkillRepository, never()).existsByResumeIdAndSkillId(any(), any());
        verify(resumeSkillRepository).save(existing);
    }

    @Test
    void delete_resumeSkillNotInResume_throwsRsk001() {
        resumeIsOwned();
        when(resumeSkillRepository.findByIdAndResumeId(RSK, RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeSkillService.delete(USER, RESUME, RSK))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RSK_001);
        verify(resumeSkillRepository, never()).delete(any());
    }
}
