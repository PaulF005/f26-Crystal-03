import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { EMPTY, catchError, finalize } from 'rxjs';
import { GameplayService, GameSession } from './gameplay.service';
import { ITopic } from 'app/entities/topic/topic.model';

@Component({
  selector: 'jhi-gameplay',
  templateUrl: './gameplay.html',
  styleUrl: './gameplay.scss',
  imports: [RouterLink],
})
export default class Gameplay implements OnDestroy, OnInit {
  protected readonly selectedGame = inject(ActivatedRoute).snapshot.paramMap.get('id');
  protected readonly gameID = this.selectedGame === 'fact-or-fiction' ? 10 : this.selectedGame === 'choose-the-outcome' ? 11 : null;

  protected readonly session = signal<GameSession | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly completed = signal(false);
  protected readonly answered = signal(false);
  protected readonly questionNumber = signal(1);
  protected readonly feedback = signal<string | null>(null);
  protected readonly currentStage = computed(() => this.session()?.currentScenario?.currentStage);
  protected readonly resolution = signal<'POSITIVE' | 'NEGATIVE' | 'INCONCLUSIVE' | null>(null);

  protected readonly gameTitle = signal('');
  protected readonly topics = signal<ITopic[]>([]);
  protected readonly selectedTopic = signal<ITopic | null>(null);

  private readonly gameplay = inject(GameplayService);
  private destroyed = false;

  // Load the available topics for the selected game
  ngOnInit(): void {
    if (this.gameID === null) return;

    this.busy.set(true);

    this.gameplay
      .getTopics(this.gameID)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: topics => {
          if (!this.destroyed) {
            this.topics.set(topics);
          }
        },
        error: () => this.error.set('Unable to load topics. Make sure you are signed in and reload the page.'),
      });
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    const session = this.session();
    if (session && !this.completed()) {
      this.abandonInBackground(session.id);
    }
  }
  // Start the selected game using the selected topic.
  protected startGame(topic: ITopic): void {
    if (this.gameID === null || this.busy() || this.session()) return;
    this.error.set(null);
    this.busy.set(true);
    this.gameplay
      .start(this.gameID, topic.id)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: session => {
          if (this.destroyed) {
            this.abandonInBackground(session.id);
            return;
          }
          this.selectedTopic.set(topic);
          this.session.set(session);
          this.gameTitle.set(session.gameTitle);
          this.completed.set(false);
          this.answered.set(false);
          this.feedback.set(null);
          this.resolution.set(null);
          this.questionNumber.set(1);
        },
        error: () => this.error.set('Unable to start the game. Make sure you are signed in and try again.'),
      });
  }

  protected answerQuestion(answerId: number): void {
    const session = this.session();
    if (!session || this.busy() || this.answered() || this.error()) return;
    this.busy.set(true);
    this.gameplay
      .answer(session.id, answerId)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: response => {
          if (this.destroyed) return;

          if (response.nextStage && session.currentScenario) {
            this.session.set({
              ...session,
              currentScenario: {
                ...session.currentScenario,
                currentStage: response.nextStage,
                stageNumber: session.currentScenario.stageNumber + 1,
              },
            });
            return;
          }
          this.resolution.set(response.result?.resolution ?? null);
          this.answered.set(true);
          this.feedback.set(
            this.selectedGame === 'choose-the-outcome'
              ? (response.result?.outcomeText ?? 'Story complete.')
              : (response.result?.feedbackText ?? 'Answer recorded.'),
          );
        },
        error: () => this.error.set('The answer could not be confirmed. Return to Games and start a new session.'),
      });
  }

  protected continueGame(): void {
    const session = this.session();
    if (!session || this.busy() || !this.answered() || this.error()) return;
    this.busy.set(true);
    this.gameplay
      .continueSession(session.id)
      .pipe(finalize(() => this.busy.set(false)))
      .subscribe({
        next: response => {
          if (this.destroyed) return;
          if (response.complete) {
            this.completed.set(true);
            this.session.set(null);
            return;
          }
          if (!response.session?.currentScenario) {
            this.error.set('The next question was unavailable. Return to Games and start a new session.');
            return;
          }
          this.session.set(response.session);
          this.questionNumber.update(number => number + 1);
          this.feedback.set(null);
          this.resolution.set(null);
          this.answered.set(false);
        },
        error: () => this.error.set('Unable to continue or save the session. Return to Games and try again.'),
      });
  }

  private abandonInBackground(sessionId: string): void {
    this.gameplay
      .abandon(sessionId)
      .pipe(catchError(() => EMPTY))
      .subscribe();
  }
}
