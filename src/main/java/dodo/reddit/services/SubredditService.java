package dodo.reddit.services;

import dodo.reddit.dto.SubredditDto;
import dodo.reddit.mapper.SubredditMapper;
import dodo.reddit.models.Subreddit;
import dodo.reddit.repositories.SubredditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Scope("singleton")
@Slf4j
@Transactional
public class SubredditService {
    private final SubredditRepository subredditRepository;
    private final SubredditMapper subredditMapperImpl;
    private final AuthService authService;

    public SubredditDto save(SubredditDto request){
        if (request.name() == null || request.name().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subreddit name is required");
        if (subredditRepository.findByName(request.name()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Subreddit " + request.name() + " already exists");

        Subreddit subreddit = subredditMapperImpl.mapDtoToSubreddit(request);
        subreddit.setUser(authService.getCurrentUser());
        subreddit = subredditRepository.save(subreddit);

        return subredditMapperImpl.mapSubredditToDto(subreddit);
    }

    @Transactional(readOnly = true)
    public List<SubredditDto> getAll() {
         return subredditRepository.findAll()
                .stream()
                .map(subredditMapperImpl::mapSubredditToDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public SubredditDto get(Long id){
        return subredditMapperImpl.mapSubredditToDto(subredditRepository.findById(id).orElseThrow());
    }

}
