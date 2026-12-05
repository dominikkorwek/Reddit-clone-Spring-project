package dodo.reddit.services;

import dodo.reddit.dto.VoteDto;
import dodo.reddit.mapper.VoteMapper;
import dodo.reddit.models.Post;
import dodo.reddit.models.User.User;
import dodo.reddit.models.Vote;
import dodo.reddit.repositories.PostRepository;
import dodo.reddit.repositories.VoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Scope;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Scope("singleton")
public class VoteService {
    private final PostRepository postRepository;
    private final VoteRepository voteRepository;
    private final AuthService authService;
    private final VoteMapper voteMapper;


    @Transactional
    public VoteDto vote(VoteDto voteDto) {
        if (voteDto.voteType() == null || voteDto.postId() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "voteType and postId are required");

        Post post = postRepository.findById(voteDto.postId()).orElseThrow();
        User user = authService.getCurrentUser();
        int direction = voteDto.voteType().getDirection();

        Optional<Vote> previous = voteRepository.findTopByPostAndUserOrderByVoteIdDesc(post, user);
        Vote vote;
        if (previous.isPresent()) {
            vote = previous.get();
            if (vote.getVoteType() == voteDto.voteType())
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "You have already voted " + voteDto.voteType() + " on this post");
            // Switching from upvote to downvote (or back) moves the count by 2.
            vote.setVoteType(voteDto.voteType());
            post.setVoteCount(post.getVoteCount() + 2 * direction);
        } else {
            vote = voteMapper.mapToVote(voteDto, post, user);
            post.setVoteCount(post.getVoteCount() + direction);
        }

        vote = voteRepository.save(vote);
        postRepository.save(post);
        return voteMapper.mapToDto(vote);
    }
}
