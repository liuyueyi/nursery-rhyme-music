#include "../../main/cpp/AudioEvents.h"
#include <cassert>
#include <vector>

int main() {
    AudioEvents queue;
    int stops = 0;
    std::vector<int> played;
    auto drain = [&] { queue.drain([&] { ++stops; }, [&](auto event) { played.push_back(event.sound); }); };
    for (int i = 0; i < 63; ++i) assert(queue.push(72, 0));
    assert(!queue.push(73, 0));
    assert(queue.push(-2, 0));
    drain();
    assert(stops == 1 && played.empty());
    assert(queue.push(73, 0));
    assert(queue.push(-3, 0));
    drain();
    assert((played == std::vector<int>{73, -3}));
    for (int i = 0; i < 63; ++i) assert(queue.push(72, 0));
    assert(queue.push(-1, 0));
    drain();
    assert(stops == 2 && played.size() == 2);

    AudioEvents concurrent;
    for (int i = 0; i < 3; ++i) assert(concurrent.push(72, 0));
    int processed = 0, resets = 0;
    concurrent.drain([&] { ++resets; }, [&](auto) {
        ++processed;
        if (processed == 1) {
            while (concurrent.push(73, 0)) {}
            assert(concurrent.push(-2, 0));
        }
    });
    assert(processed == 1 && resets == 1);
    concurrent.drain([&] { ++resets; }, [&](auto) { ++processed; });
    assert(processed == 1 && resets == 1);
    assert(concurrent.push(74, 0));
    concurrent.drain([&] { ++resets; }, [&](auto event) { assert(event.sound == 74); ++processed; });
    assert(processed == 2 && resets == 1);
}
